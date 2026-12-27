package com.fitzy.fitpulse.feature.nutrition

import android.graphics.Bitmap
import android.util.Base64
import com.fitzy.fitpulse.core.prefs.Prefs
import com.fitzy.fitpulse.domain.MEAL_PROMPT
import com.fitzy.fitpulse.domain.MealEstimate
import com.fitzy.fitpulse.domain.geminiRequestBody
import com.fitzy.fitpulse.domain.geminiText
import com.fitzy.fitpulse.domain.parseMeal
import com.fitzy.fitpulse.domain.parseProduct
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.ImagePart
import com.google.mlkit.genai.prompt.TextPart
import com.google.mlkit.genai.prompt.generateContentRequest
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A message that is safe to show the user. */
class ScanException(message: String) : Exception(message)

interface FoodRecognizer {
    suspend fun analyse(photo: Bitmap): MealEstimate
}

private fun MealEstimate?.orFail() =
    this?.takeIf { it.name.isNotBlank() } ?: throw ScanException("No food estimate. Retake the photo or enter it by hand.")

/** On-device first; the cloud only when the phone cannot do it and the user has consented. */
class FallbackRecognizer(private val prefs: Prefs, private val background: CoroutineScope) : FoodRecognizer {
    override suspend fun analyse(photo: Bitmap): MealEstimate {
        val onDevice = try {
            nano(photo)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        return onDevice ?: cloud(photo)
    }

    private suspend fun nano(photo: Bitmap): MealEstimate? {
        val model = Generation.getClient()
        try {
            val status = model.checkStatus()
            if (status == FeatureStatus.DOWNLOADABLE) download()
            if (status != FeatureStatus.AVAILABLE) return null
            val response = model.generateContent(generateContentRequest(ImagePart(photo), TextPart(MEAL_PROMPT)) {})
            return response.candidates.firstOrNull()?.text?.let(::parseMeal)?.takeIf { it.name.isNotBlank() }
        } finally {
            model.close()
        }
    }

    /** Fetches Gemini Nano for later scans; this scan uses the fallback. */
    private fun download() {
        background.launch {
            val model = Generation.getClient()
            try {
                model.download().collect {}
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The next scan checks the status again.
            } finally {
                model.close()
            }
        }
    }

    private suspend fun cloud(photo: Bitmap): MealEstimate {
        val settings = prefs.settings.first()
        val key = prefs.readKey()
        if (!settings.cloudConsent || key == null) {
            throw ScanException("This phone cannot analyse the photo. Turn on cloud scan in Settings, or enter it by hand.")
        }
        val jpeg = ByteArrayOutputStream().also { photo.compress(Bitmap.CompressFormat.JPEG, 85, it) }.toByteArray()
        val response = http(
            "https://generativelanguage.googleapis.com/v1beta/interactions",
            headers = mapOf("x-goog-api-key" to key, "Content-Type" to "application/json"),
            body = geminiRequestBody(settings.model, Base64.encodeToString(jpeg, Base64.NO_WRAP)),
        )
        return geminiText(response)?.let(::parseMeal).orFail()
    }
}

suspend fun lookUpBarcode(code: String): MealEstimate {
    if (!code.matches(Regex("\\d{6,14}"))) throw ScanException("That is not a product barcode.")
    val response = http("https://world.openfoodfacts.org/api/v2/product/$code.json?fields=product_name,nutriments")
    return parseProduct(response) ?: throw ScanException("Product or its calories not found. Enter it by hand.")
}

private suspend fun http(url: String, headers: Map<String, String> = emptyMap(), body: String? = null): String =
    withContext(Dispatchers.IO) {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 60_000
            connection.setRequestProperty("User-Agent", "FitPulse/0.1")
            headers.forEach { (name, value) -> connection.setRequestProperty(name, value) }
            if (body != null) {
                connection.doOutput = true
                connection.outputStream.use { it.write(body.toByteArray()) }
            }
            val status = connection.responseCode
            if (status !in 200..299) {
                throw ScanException(
                    when (status) {
                        400, 401, 403 -> "The request was refused. Check your API key and model in Settings."
                        404 -> "Not found. Check the model name in Settings, or enter it by hand."
                        429 -> "Too many requests. Try again later."
                        else -> "The service failed (HTTP $status)."
                    },
                )
            }
            connection.inputStream.bufferedReader().use { it.readText() }
        } catch (e: java.io.IOException) {
            throw ScanException("Network error. Check your connection.")
        } finally {
            connection.disconnect()
        }
    }
