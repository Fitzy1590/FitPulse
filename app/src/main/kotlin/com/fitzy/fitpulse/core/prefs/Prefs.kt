package com.fitzy.fitpulse.core.prefs

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.fitzy.fitpulse.domain.MOVE_MINUTES
import com.fitzy.fitpulse.domain.Pace
import com.fitzy.fitpulse.domain.Sex
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

const val DEFAULT_MODEL = "gemini-3.8-flash"

data class Settings(
    val heightCm: Double? = null,
    val ageYears: Int? = null,
    val sex: Sex? = null,
    val targetKg: Double? = null,
    val cloudConsent: Boolean = false,
    val hasKey: Boolean = false,
    val model: String = DEFAULT_MODEL,
    val waterReminders: Boolean = true,
    val sedentaryAlerts: Boolean = true,
    val moveMinutes: Int = 60,
    val pace: Pace = Pace.KEEP,
    val budgetKcal: Int? = null,
    val theme: String = "SLATE",
    val onboarded: Boolean = false,
)

private val Context.store by preferencesDataStore("settings")

private val HEIGHT = doublePreferencesKey("height_cm")
private val AGE = intPreferencesKey("age")
private val SEX = stringPreferencesKey("sex")
private val TARGET = doublePreferencesKey("target_kg")
private val CONSENT = booleanPreferencesKey("cloud_consent")
private val KEY = stringPreferencesKey("gemini_key")
private val MODEL = stringPreferencesKey("model")
private val WATER = booleanPreferencesKey("water_reminders")
private val SEDENTARY = booleanPreferencesKey("sedentary_alerts")
private val MOVE = intPreferencesKey("move_minutes")
private val PACE = stringPreferencesKey("pace")
private val BUDGET = intPreferencesKey("budget_kcal")
private val THEME = stringPreferencesKey("theme")
private val ONBOARDED = booleanPreferencesKey("onboarded")

class Prefs(private val context: Context) {
    val settings = context.store.data.map {
        Settings(
            heightCm = it[HEIGHT], ageYears = it[AGE],
            sex = Sex.entries.firstOrNull { s -> s.name == it[SEX] },
            targetKg = it[TARGET], cloudConsent = it[CONSENT] ?: false, hasKey = it[KEY] != null,
            model = it[MODEL] ?: DEFAULT_MODEL,
            waterReminders = it[WATER] ?: true, sedentaryAlerts = it[SEDENTARY] ?: true,
            moveMinutes = (it[MOVE] ?: 60).coerceIn(MOVE_MINUTES),
            pace = Pace.entries.firstOrNull { p -> p.name == it[PACE] } ?: Pace.KEEP,
            budgetKcal = it[BUDGET], theme = it[THEME] ?: "SLATE", onboarded = it[ONBOARDED] ?: false,
        )
    }

    suspend fun save(s: Settings) {
        context.store.edit {
            if (s.heightCm == null) it.remove(HEIGHT) else it[HEIGHT] = s.heightCm
            if (s.ageYears == null) it.remove(AGE) else it[AGE] = s.ageYears
            if (s.targetKg == null) it.remove(TARGET) else it[TARGET] = s.targetKg
            if (s.sex == null) it.remove(SEX) else it[SEX] = s.sex.name
            it[MOVE] = s.moveMinutes.coerceIn(MOVE_MINUTES)
            it[PACE] = s.pace.name
            if (s.budgetKcal == null) it.remove(BUDGET) else it[BUDGET] = s.budgetKcal
            it[THEME] = s.theme
            it[ONBOARDED] = s.onboarded
            it[CONSENT] = s.cloudConsent
            it[MODEL] = s.model.trim().ifEmpty { DEFAULT_MODEL }
            it[WATER] = s.waterReminders
            it[SEDENTARY] = s.sedentaryAlerts
        }
    }

    /** Blank removes the key. */
    suspend fun saveKey(plain: String) {
        context.store.edit { if (plain.isBlank()) it.remove(KEY) else it[KEY] = encrypt(plain.trim()) }
    }

    suspend fun readKey(): String? {
        val stored = context.store.data.first()[KEY]
        return stored?.let { runCatching { decrypt(it) }.getOrNull() }
    }

    private fun secret(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build(),
        )
        return generator.generateKey()
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORM).apply { init(Cipher.ENCRYPT_MODE, secret()) }
        return Base64.encodeToString(cipher.iv + cipher.doFinal(plain.toByteArray()), Base64.NO_WRAP)
    }

    private fun decrypt(stored: String): String {
        val bytes = Base64.decode(stored, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORM)
        cipher.init(Cipher.DECRYPT_MODE, secret(), GCMParameterSpec(128, bytes, 0, 12))
        return String(cipher.doFinal(bytes, 12, bytes.size - 12))
    }

    private companion object {
        const val ALIAS = "fitpulse_api_key"
        const val TRANSFORM = "AES/GCM/NoPadding"
    }
}
