package pl.oemunlock.assistant.domain

import pl.oemunlock.assistant.domain.catalog.BrandCatalog
import pl.oemunlock.assistant.domain.catalog.ModelCatalog

/** Łączy zasady marki z danymi konkretnego urządzenia. */
object CompatibilityEngine {

    fun analyze(request: AnalysisRequest): Report {
        val brand = request.selectedBrand
        val policy = BrandCatalog.policyFor(brand)
        val snapshot = request.snapshot
        // Dane telefonu stosujemy tylko wtedy, gdy wybrana marka to marka tego telefonu.
        val own = snapshot?.takeIf { sameFamily(detectedBrand(it), brand) }
        val manual = request.manualModel?.trim()?.takeIf { it.isNotEmpty() }
        val modelCode = own?.model ?: manual

        var verdict = policy.verdict
        var headline = policy.headline
        var steps = policy.steps
        var commands = policy.commands
        val reasons = policy.reasons.toMutableList()

        fun block(why: String) {
            verdict = Verdict.NOT_SUPPORTED
            headline = why
            reasons.add(0, why)
            steps = emptyList()
            commands = emptyList()
        }

        if (snapshot != null && own == null) {
            reasons.add("Wybrana marka różni się od marki tego telefonu – pokazuję ogólne zasady, bez diagnozy.")
        }

        if (brand == Brand.SAMSUNG) {
            val oneUi = own?.oneUiVersion
            val newOneUi = (oneUi != null && oneUi >= 8.0) ||
                (oneUi == null && own != null && own.sdk >= 36)
            when {
                newOneUi -> block("Ten telefon ma One UI 8 lub nowsze – odblokowanie usunięte.")
                modelCode != null && ModelCatalog.isUsSamsung(modelCode) ->
                    block("To wersja z USA ($modelCode) – bootloader nie podlega odblokowaniu.")
            }
        }

        if (isXiaomiFamily(brand) && own != null && isChinaXiaomi(own)) {
            block("To wersja na Chiny kontynentalne – brak oficjalnego odblokowania.")
        }

        if (brand == Brand.ONEPLUS && modelCode != null && modelCode.uppercase().matches(Regex("^P[A-Z]{2}\\d{3}$"))) {
            verdict = Verdict.CONDITIONAL
            headline = "Prawdopodobnie model chiński – może wymagać Deep Testing"
        }

        if (own != null && own.oemUnlockSupportedProp == "0") {
            block("System zgłasza ro.oem_unlock_supported=0 – ten egzemplarz nie obsługuje odblokowania.")
        }

        if (own?.bootloader == BootloaderState.UNLOCKED) {
            verdict = Verdict.ALREADY_UNLOCKED
            headline = "Bootloader jest już odblokowany"
            reasons.clear()
            reasons.add("Źródło: ${own.bootloaderSource}.")
            steps = emptyList()
            commands = emptyList()
        }

        return Report(
            brand = brand,
            modelName = modelName(brand, own, manual),
            fromThisDevice = own != null,
            verdict = verdict,
            headline = headline,
            reasons = reasons,
            alternative = policy.alternative,
            methodName = policy.methodName,
            steps = steps,
            commands = commands,
            components = policy.components,
            warnings = policy.warnings,
            tempRoot = tempRoot(brand, own)
        )
    }

    fun toggleAdvice(brand: Brand, answer: ToggleAnswer): String = when (answer) {
        ToggleAnswer.NOT_CHECKED ->
            "Otwórz opcje programisty i zaznacz, jak wygląda „Zdjęcie blokady OEM”."
        ToggleAnswer.AVAILABLE ->
            "Przełącznik jest dostępny. Włącz go i kontynuuj według kroków. Sam przełącznik niczego jeszcze nie odblokowuje."
        ToggleAnswer.GREYED_OUT -> when {
            brand == Brand.PIXEL -> "Wyszarzony przełącznik na Pixelu zwykle oznacza blokadę operatora. Poproś operatora o jej zdjęcie. Sprawdź też połączenie z internetem i uruchom telefon ponownie."
            brand == Brand.SAMSUNG -> "Sprawdź internet, datę i konta służbowe. Jeśli nadal jest wyszarzony, odblokowanie jest zablokowane (operator, firma lub Samsung)."
            isXiaomiFamily(brand) -> "Zaloguj konto Mi, włącz dane komórkowe i sprawdź, czy wniosek został zatwierdzony."
            else -> "Połącz z internetem i uruchom ponownie. Trwale wyszarzony przełącznik oznacza blokadę operatora, firmy (MDM) lub producenta."
        }
        ToggleAnswer.MISSING -> when (brand) {
            Brand.SAMSUNG -> "Brak przełącznika na Samsungu oznacza, że to oprogramowanie nie pozwala na odblokowanie. Nie obchodź tego."
            else -> "Brak przełącznika zwykle oznacza, że urządzenie nie obsługuje odblokowania. Potwierdź u producenta."
        }
    }

    fun detectedBrand(s: DeviceSnapshot): Brand = Brand.detect(s.manufacturer, s.brand, s.model)

    private fun isXiaomiFamily(b: Brand) = b == Brand.XIAOMI || b == Brand.REDMI || b == Brand.POCO

    private fun sameFamily(a: Brand, b: Brand) = a == b || (isXiaomiFamily(a) && isXiaomiFamily(b))

    private fun isChinaXiaomi(s: DeviceSnapshot): Boolean =
        s.miuiRegion?.equals("CN", ignoreCase = true) == true ||
            s.buildIncremental.uppercase().contains("CNXM")

    private fun modelName(brand: Brand, own: DeviceSnapshot?, manual: String?): String {
        if (own == null) return manual?.let { "${brand.displayName} $it (wpisany ręcznie)" }
            ?: "${brand.displayName} – model nieznany"
        val known = when (brand) {
            Brand.PIXEL -> ModelCatalog.pixels[own.device]
            Brand.SAMSUNG -> ModelCatalog.samsungName(own.model)
            else -> null
        }
        val name = known ?: own.marketName?.takeIf { it.isNotBlank() } ?: own.model
        return if (name == own.model) name else "$name (${own.model})"
    }

    private fun tempRoot(brand: Brand, own: DeviceSnapshot?): String {
        val noExploits = " Aplikacja nie obsługuje metod wykorzystujących luki w zabezpieczeniach."
        if (brand == Brand.PIXEL && own != null && own.device in ModelCatalog.pixelsWithDocumentedTempBoot) {
            val state = if (own.bootloader == BootloaderState.UNLOCKED) {
                "Twój bootloader jest odblokowany."
            } else {
                "Wymaga wcześniej odblokowanego bootloadera."
            }
            return "Warunkowo: dla tego modelu społeczność opisuje tymczasowe uruchomienie obrazu boot " +
                "poprawionego w Magisk poleceniem „fastboot boot”. $state Obraz musi pochodzić z dokładnie " +
                "tej samej kompilacji. Nie jest to metoda Google i może nie działać na nowszym oprogramowaniu." + noExploits
        }
        if (own == null && brand == Brand.PIXEL) {
            return "Nie można ocenić bez wykrycia modelu." + noExploits
        }
        return "Brak udokumentowanej, bezpiecznej metody temp root dla tego urządzenia." + noExploits
    }
}
