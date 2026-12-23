package pl.oemunlock.assistant.domain.catalog

/**
 * Nazwy handlowe i cechy konkretnych modeli.
 * Aby dodać model, dopisz wpis do odpowiedniej mapy.
 */
object ModelCatalog {

    /** Kluczem jest Build.DEVICE (nazwa kodowa). */
    val pixels: Map<String, String> = mapOf(
        "sailfish" to "Pixel", "marlin" to "Pixel XL",
        "walleye" to "Pixel 2", "taimen" to "Pixel 2 XL",
        "blueline" to "Pixel 3", "crosshatch" to "Pixel 3 XL",
        "sargo" to "Pixel 3a", "bonito" to "Pixel 3a XL",
        "flame" to "Pixel 4", "coral" to "Pixel 4 XL",
        "sunfish" to "Pixel 4a", "bramble" to "Pixel 4a 5G",
        "redfin" to "Pixel 5", "barbet" to "Pixel 5a",
        "oriole" to "Pixel 6", "raven" to "Pixel 6 Pro", "bluejay" to "Pixel 6a",
        "panther" to "Pixel 7", "cheetah" to "Pixel 7 Pro", "lynx" to "Pixel 7a",
        "tangorpro" to "Pixel Tablet", "felix" to "Pixel Fold",
        "shiba" to "Pixel 8", "husky" to "Pixel 8 Pro", "akita" to "Pixel 8a",
        "tokay" to "Pixel 9", "caiman" to "Pixel 9 Pro", "komodo" to "Pixel 9 Pro XL",
        "comet" to "Pixel 9 Pro Fold", "tegu" to "Pixel 9a",
        "frankel" to "Pixel 10", "blazer" to "Pixel 10 Pro", "mustang" to "Pixel 10 Pro XL",
        "rango" to "Pixel 10 Pro Fold", "stallion" to "Pixel 10a"
    )

    /** Modele z ramdyskiem w boot.img, dla których opisywano „fastboot boot”. */
    val pixelsWithDocumentedTempBoot: Set<String> = setOf(
        "blueline", "crosshatch", "sargo", "bonito", "flame", "coral",
        "sunfish", "bramble", "redfin", "barbet"
    )

    /** Kluczem jest początek kodu modelu (bez litery regionu). */
    private val samsung: Map<String, String> = mapOf(
        "SM-S901" to "Galaxy S22", "SM-S906" to "Galaxy S22+", "SM-S908" to "Galaxy S22 Ultra",
        "SM-S911" to "Galaxy S23", "SM-S916" to "Galaxy S23+", "SM-S918" to "Galaxy S23 Ultra",
        "SM-S921" to "Galaxy S24", "SM-S926" to "Galaxy S24+", "SM-S928" to "Galaxy S24 Ultra",
        "SM-S931" to "Galaxy S25", "SM-S936" to "Galaxy S25+", "SM-S938" to "Galaxy S25 Ultra",
        "SM-A546" to "Galaxy A54 5G", "SM-A556" to "Galaxy A55 5G",
        "SM-F741" to "Galaxy Z Flip6", "SM-F956" to "Galaxy Z Fold6"
    )

    fun samsungName(model: String): String? =
        samsung.entries.firstOrNull { model.uppercase().startsWith(it.key) }?.value

    private val usSamsung = Regex("^SM-[A-Z]\\d{3,4}U1?$")

    fun isUsSamsung(model: String): Boolean = usSamsung.matches(model.uppercase())
}
