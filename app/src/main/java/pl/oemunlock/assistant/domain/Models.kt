package pl.oemunlock.assistant.domain

enum class Brand(val displayName: String) {
    SAMSUNG("Samsung"),
    XIAOMI("Xiaomi"),
    REDMI("Redmi"),
    POCO("POCO"),
    MOTOROLA("Motorola"),
    ONEPLUS("OnePlus"),
    PIXEL("Google Pixel"),
    HUAWEI("Huawei"),
    SONY("Sony"),
    REALME("Realme"),
    INFINIX("Infinix"),
    OTHER("Inne");

    companion object {
        fun detect(manufacturer: String, brand: String, model: String): Brand {
            val m = manufacturer.lowercase()
            val b = brand.lowercase()
            return when {
                b == "redmi" -> REDMI
                b == "poco" -> POCO
                m.contains("xiaomi") || b == "xiaomi" -> XIAOMI
                m.contains("samsung") -> SAMSUNG
                m.contains("motorola") || b == "motorola" -> MOTOROLA
                m.contains("oneplus") || b == "oneplus" -> ONEPLUS
                m.contains("google") && model.startsWith("Pixel", ignoreCase = true) -> PIXEL
                m.contains("huawei") || b == "huawei" -> HUAWEI
                m.contains("sony") -> SONY
                m.contains("realme") || b == "realme" -> REALME
                m.contains("infinix") || b.contains("infinix") -> INFINIX
                else -> OTHER
            }
        }
    }
}

enum class BootloaderState { LOCKED, UNLOCKED, UNKNOWN }

enum class Verdict { SUPPORTED, CONDITIONAL, NOT_SUPPORTED, UNKNOWN, ALREADY_UNLOCKED }

/** Odpowiedź użytkownika: aplikacja bez uprawnień systemowych nie może sama odczytać przełącznika. */
enum class ToggleAnswer { NOT_CHECKED, AVAILABLE, GREYED_OUT, MISSING }

/** Dane odczytane z telefonu (tylko po wyrażeniu zgody). */
data class DeviceSnapshot(
    val manufacturer: String,
    val brand: String,
    val model: String,
    val device: String,
    val marketName: String?,
    val androidRelease: String,
    val sdk: Int,
    val securityPatch: String,
    val buildIncremental: String,
    val oneUiVersion: Double?,
    val miuiRegion: String?,
    val oemUnlockSupportedProp: String?,
    val bootloader: BootloaderState,
    val bootloaderSource: String,
    val developerOptionsEnabled: Boolean,
    val usbDebuggingEnabled: Boolean,
    val batteryPercent: Int?
)

data class AnalysisRequest(
    val selectedBrand: Brand,
    /** null, gdy nie ma zgody na wykrywanie. */
    val snapshot: DeviceSnapshot?,
    val manualModel: String? = null
)

data class Command(val description: String, val command: String)

data class Component(
    val name: String,
    val description: String,
    val url: String,
    val thirdParty: Boolean = false
)

data class Report(
    val brand: Brand,
    val modelName: String,
    /** true, gdy raport opiera się na danych z tego telefonu. */
    val fromThisDevice: Boolean,
    val verdict: Verdict,
    val headline: String,
    val reasons: List<String>,
    val alternative: String?,
    val methodName: String,
    val steps: List<String>,
    val commands: List<Command>,
    val components: List<Component>,
    val warnings: List<String>,
    val tempRoot: String
)
