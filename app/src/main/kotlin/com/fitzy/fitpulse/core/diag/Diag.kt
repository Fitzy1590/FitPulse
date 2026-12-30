package com.fitzy.fitpulse.core.diag

import android.content.Context
import android.os.Build
import com.fitzy.fitpulse.domain.redact
import java.io.File
import java.time.Instant

private const val MAX_BYTES = 64 * 1024

/**
 * Off by default: every call is one boolean check until the user turns it on.
 * Lines are redacted before they are written, and nothing leaves the phone unless the user exports it.
 */
object Diag {
    @Volatile private var on = false
    private var file: File? = null

    fun install(context: Context) {
        file = File(context.filesDir, "diagnostics.log")
        on = File(context.filesDir, "diagnostics.on").exists()
        val next = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            error("crash", error)
            next?.uncaughtException(thread, error)
        }
    }

    val enabled get() = on

    /** Turning it off also deletes what was collected. */
    fun enable(context: Context, value: Boolean) {
        val flag = File(context.filesDir, "diagnostics.on")
        if (value) flag.createNewFile() else { flag.delete(); file?.delete() }
        on = value
    }

    /** Never pass user content; the exception's own message is redacted. */
    @Synchronized
    fun error(where: String, error: Throwable) {
        if (!on) return
        val log = file ?: return
        runCatching {
            val entry = redact("${Instant.now()} $where\n${error.stackTraceToString().take(4000)}\n")
            val kept = if (log.length() > MAX_BYTES) log.readText().takeLast(MAX_BYTES / 2) else null
            if (kept != null) log.writeText(kept)
            log.appendText(entry)
        }
    }

    /** One text file: system details, the given state and the timestamped errors. */
    fun report(version: String, state: List<String>): String = buildString {
        appendLine("FitPulse diagnostic package, ${Instant.now()}")
        appendLine("App $version, Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}), ${Build.MANUFACTURER} ${Build.MODEL}")
        appendLine()
        state.forEach { appendLine(redact(it)) }
        appendLine()
        appendLine("Errors:")
        append(file?.takeIf { it.exists() }?.readText() ?: "none recorded")
    }
}
