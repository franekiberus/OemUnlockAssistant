package pl.oemunlock.assistant.device

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings
import pl.oemunlock.assistant.domain.BootloaderState
import pl.oemunlock.assistant.domain.DeviceSnapshot

/** Odczytuje dane telefonu. Nie wymaga żadnych uprawnień i niczego nie modyfikuje. */
class DeviceInspector(private val context: Context) {

    fun read(): DeviceSnapshot {
        val (state, source) = bootloader()
        return DeviceSnapshot(
            manufacturer = Build.MANUFACTURER,
            brand = Build.BRAND,
            model = Build.MODEL,
            device = Build.DEVICE,
            marketName = firstProp(
                "ro.product.marketname",
                "ro.product.vendor.marketname",
                "ro.config.marketing_name"
            ),
            androidRelease = Build.VERSION.RELEASE,
            sdk = Build.VERSION.SDK_INT,
            securityPatch = Build.VERSION.SECURITY_PATCH,
            buildIncremental = Build.VERSION.INCREMENTAL,
            oneUiVersion = oneUiVersion(),
            miuiRegion = firstProp("ro.miui.region"),
            oemUnlockSupportedProp = firstProp("ro.oem_unlock_supported"),
            bootloader = state,
            bootloaderSource = source,
            developerOptionsEnabled = globalFlag(Settings.Global.DEVELOPMENT_SETTINGS_ENABLED),
            usbDebuggingEnabled = globalFlag(Settings.Global.ADB_ENABLED),
            batteryPercent = battery()
        )
    }

    private fun bootloader(): Pair<BootloaderState, String> {
        val attestation = AttestationReader.read()
        if (attestation != null && attestation.hardwareBacked) {
            val state = if (attestation.deviceLocked) BootloaderState.LOCKED else BootloaderState.UNLOCKED
            return state to "sprzętowa atestacja klucza"
        }
        // Właściwości systemowe bywają niedostępne dla aplikacji (SELinux).
        return when (firstProp("ro.boot.flash.locked")) {
            "1" -> BootloaderState.LOCKED to "właściwość ro.boot.flash.locked"
            "0" -> BootloaderState.UNLOCKED to "właściwość ro.boot.flash.locked"
            else -> when (firstProp("ro.boot.verifiedbootstate")) {
                "orange" -> BootloaderState.UNLOCKED to "stan Verified Boot: orange"
                "green" -> BootloaderState.LOCKED to "stan Verified Boot: green"
                else -> BootloaderState.UNKNOWN to "system nie udostępnia tej informacji"
            }
        }
    }

    private fun firstProp(vararg names: String): String? {
        for (name in names) {
            val value = try {
                val process = ProcessBuilder("/system/bin/getprop", name).start()
                val text = process.inputStream.bufferedReader().use { it.readText() }.trim()
                process.waitFor()
                text
            } catch (e: Exception) {
                ""
            }
            if (value.isNotEmpty()) return value
        }
        return null
    }

    /** Pole SEM_PLATFORM_INT istnieje tylko na Samsungach, np. 170000 = One UI 8.0. */
    private fun oneUiVersion(): Double? = try {
        val sem = Build.VERSION::class.java.getDeclaredField("SEM_PLATFORM_INT").getInt(null)
        val code = sem - 90000
        if (code < 0) null else (code / 10000) + ((code % 10000) / 100) / 10.0
    } catch (e: Exception) {
        null
    }

    private fun globalFlag(name: String): Boolean =
        Settings.Global.getInt(context.contentResolver, name, 0) == 1

    private fun battery(): Int? {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return null
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        return if (level >= 0 && scale > 0) level * 100 / scale else null
    }
}
