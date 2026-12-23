package pl.oemunlock.assistant.ui

import android.content.Context
import pl.oemunlock.assistant.domain.DeviceSnapshot
import pl.oemunlock.assistant.domain.Report

/** Wynik bieżącej analizy (tylko w pamięci – nic nie jest wysyłane ani zapisywane). */
object Session {
    var report: Report? = null
    var snapshot: DeviceSnapshot? = null
}

object Prefs {
    private const val FILE = "oem_assistant"
    private const val CONSENT = "detect_consent"

    fun of(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun consent(context: Context): Boolean? {
        val prefs = of(context)
        return if (prefs.contains(CONSENT)) prefs.getBoolean(CONSENT, false) else null
    }

    fun setConsent(context: Context, value: Boolean) {
        of(context).edit().putBoolean(CONSENT, value).apply()
    }
}
