package pl.oemunlock.assistant.domain.catalog

import pl.oemunlock.assistant.domain.Brand
import pl.oemunlock.assistant.domain.Command
import pl.oemunlock.assistant.domain.Component
import pl.oemunlock.assistant.domain.Verdict

data class BrandPolicy(
    val verdict: Verdict,
    val headline: String,
    val methodName: String,
    val reasons: List<String>,
    val alternative: String? = null,
    val steps: List<String> = emptyList(),
    val commands: List<Command> = emptyList(),
    val components: List<Component> = emptyList(),
    val warnings: List<String> = emptyList()
)

/** Zasady producentów. Stan wiedzy: [VERIFIED_ON]. Nowa marka = wpis w [Brand] i tutaj. */
object BrandCatalog {

    const val VERIFIED_ON = "24.12.2026"

    private val platformTools = Component(
        "Android SDK Platform-Tools",
        "Oficjalne adb i fastboot od Google (na komputer).",
        "https://developer.android.com/tools/releases/platform-tools"
    )
    private val aospDocs = Component(
        "Dokumentacja AOSP: blokada bootloadera",
        "Opis standardowego mechanizmu fastboot.",
        "https://source.android.com/docs/core/architecture/bootloader/locking_unlocking"
    )

    private val enableDeveloper = listOf(
        "Zrób pełną kopię zapasową. Odblokowanie usuwa wszystkie dane.",
        "Ustawienia → Informacje o telefonie → stuknij 7 razy „Numer kompilacji”.",
        "Opcje programisty → włącz „Zdjęcie blokady OEM” i „Debugowanie USB”."
    )

    private val rebootToFastboot = listOf(
        Command("Sprawdź połączenie ADB", "adb devices"),
        Command("Uruchom ponownie do bootloadera", "adb reboot bootloader"),
        Command("Sprawdź połączenie fastboot", "fastboot devices"),
        Command("Czy wolno odblokować? (1 = tak)", "fastboot flashing get_unlock_ability")
    )

    private val flashingUnlock =
        Command("Odblokuj (USUWA DANE, potwierdź na telefonie)", "fastboot flashing unlock")

    private val commonWarnings = listOf(
        "Odblokowanie czyści pamięć telefonu.",
        "Może unieważnić gwarancję (zależnie od producenta i kraju).",
        "Aplikacje bankowe i płatności zbliżeniowe mogą przestać działać."
    )

    private val xiaomi = BrandPolicy(
        verdict = Verdict.CONDITIONAL,
        headline = "Możliwe tylko po zatwierdzeniu wniosku przez Xiaomi",
        methodName = "Xiaomi Community + Mi Unlock",
        reasons = listOf(
            "HyperOS wymaga zgody przyznanej w aplikacji Xiaomi Community.",
            "Obowiązują dzienne limity wniosków i limity urządzeń na konto."
        ),
        alternative = "Jeśli wniosek zostanie odrzucony, pozostań przy zablokowanym bootloaderze i spróbuj w późniejszym terminie.",
        steps = enableDeveloper + listOf(
            "W aplikacji Xiaomi Community (region Global) złóż wniosek o odblokowanie.",
            "Opcje programisty → „Stan Mi Unlock” → dodaj konto i urządzenie (przez dane komórkowe).",
            "Na komputerze z Windows uruchom Mi Unlock i zaloguj to samo konto.",
            "Wyłącz telefon, przytrzymaj Zmniejsz głośność + Zasilanie (FASTBOOT) i podłącz USB.",
            "W Mi Unlock wybierz „Unlock”. Jeśli narzędzie podaje czas oczekiwania, odczekaj go."
        ),
        commands = listOf(Command("Sprawdź połączenie fastboot", "fastboot devices")),
        components = listOf(
            Component("Mi Unlock", "Oficjalne narzędzie Xiaomi.", "https://en.miui.com/unlock/"),
            platformTools
        ),
        warnings = commonWarnings + "Nie używaj płatnych „usług odblokowania” ani nieoficjalnych narzędzi."
    )

    private val policies: Map<Brand, BrandPolicy> = mapOf(
        Brand.PIXEL to BrandPolicy(
            verdict = Verdict.SUPPORTED,
            headline = "Oficjalnie obsługiwane (poza wersjami z blokadą operatora)",
            methodName = "fastboot flashing unlock",
            reasons = listOf("Pixele kupione bez blokady operatora obsługują standardową metodę AOSP."),
            steps = enableDeveloper + listOf(
                "Podłącz telefon do komputera i wykonaj polecenia poniżej.",
                "Na ekranie bootloadera wybierz przyciskami głośności „Unlock” i potwierdź Zasilaniem."
            ),
            commands = rebootToFastboot + flashingUnlock,
            components = listOf(
                platformTools,
                Component("Obrazy fabryczne Pixel", "Do przywrócenia systemu. Wybierz dokładnie swój model.", "https://developers.google.com/android/images"),
                Component("Android Flash Tool", "Oficjalne flashowanie z przeglądarki.", "https://flash.android.com"),
                Component("Google USB Driver", "Sterownik dla Windows.", "https://developer.android.com/studio/run/win-usb"),
                aospDocs
            ),
            warnings = commonWarnings
        ),
        Brand.SAMSUNG to BrandPolicy(
            verdict = Verdict.CONDITIONAL,
            headline = "Zależy od wersji One UI i regionu",
            methodName = "Download Mode (tylko One UI 7 i starsze)",
            reasons = listOf(
                "Według licznych doniesień od One UI 8 Samsung usunął odblokowanie (firma nie wydała oświadczenia).",
                "Wersje z USA (kody kończące się na U / U1) nie pozwalają na odblokowanie."
            ),
            alternative = "Bez odblokowania nadal możesz używać ADB i debugowania USB, np. do wyłączania aplikacji dla użytkownika.",
            steps = listOf(
                "NIE aktualizuj do One UI 8, jeśli chcesz zachować możliwość odblokowania.",
                "Zrób kopię zapasową.",
                "Włącz opcje programisty i sprawdź, czy istnieje „Zdjęcie blokady OEM”. Brak przełącznika = koniec.",
                "Włącz przełącznik i wyłącz telefon.",
                "Przytrzymaj oba przyciski głośności i podłącz kabel USB do komputera (Download Mode).",
                "Przytrzymaj Zwiększ głośność, aby wejść w ekran odblokowania, i potwierdź."
            ),
            components = listOf(aospDocs),
            warnings = commonWarnings + "Odblokowanie i modyfikacje mogą trwale przepalić bit Knox."
        ),
        Brand.XIAOMI to xiaomi,
        Brand.REDMI to xiaomi,
        Brand.POCO to xiaomi,
        Brand.MOTOROLA to BrandPolicy(
            verdict = Verdict.CONDITIONAL,
            headline = "Oficjalny kod od Motoroli dla kwalifikujących się modeli",
            methodName = "Kod odblokowujący z portalu Motorola",
            reasons = listOf(
                "O tym, czy egzemplarz się kwalifikuje, decyduje portal Motoroli.",
                "Wersje operatorów z USA są zwykle wykluczone."
            ),
            alternative = "Jeśli portal odrzuci urządzenie, nie ma oficjalnej drogi odblokowania.",
            steps = enableDeveloper + listOf(
                "Uruchom bootloader i pobierz dane odblokowania (polecenia poniżej).",
                "Połącz zwrócone linie w jeden ciąg bez spacji i przedrostków „(bootloader)”.",
                "Zaloguj się w portalu Motoroli, wklej ciąg i sprawdź, czy urządzenie się kwalifikuje.",
                "Kod otrzymany e-mailem wpisz w ostatnim poleceniu."
            ),
            commands = listOf(
                Command("Uruchom ponownie do bootloadera", "adb reboot bootloader"),
                Command("Dane do portalu", "fastboot oem get_unlock_data"),
                Command("Odblokuj (USUWA DANE); zastąp KOD", "fastboot oem unlock KOD")
            ),
            components = listOf(
                Component("Motorola – odblokowanie bootloadera", "Oficjalny portal z kodami.", "https://en-us.support.motorola.com/app/standalone/bootloader/unlock-your-device-a"),
                platformTools
            ),
            warnings = commonWarnings
        ),
        Brand.ONEPLUS to BrandPolicy(
            verdict = Verdict.SUPPORTED,
            headline = "Obsługiwane na modelach globalnych; wyjątki poniżej",
            methodName = "fastboot flashing unlock",
            reasons = listOf(
                "Wersje T-Mobile/MVNO z USA wymagają tokenu od OnePlus i dowodu zakupu.",
                "Chińskie modele wydane z ColorOS 16+ wymagają programu Deep Testing.",
                "OnePlus 16 i nowsze (także indyjskie) również mogą wymagać Deep Testing."
            ),
            alternative = "Gdy polecenie jest odrzucane, złóż wniosek o token lub Deep Testing u producenta.",
            steps = enableDeveloper + listOf(
                "Wykonaj polecenia poniżej.",
                "Na ekranie telefonu potwierdź odblokowanie."
            ),
            commands = rebootToFastboot + flashingUnlock,
            components = listOf(platformTools, aospDocs),
            warnings = commonWarnings
        ),
        Brand.HUAWEI to BrandPolicy(
            verdict = Verdict.NOT_SUPPORTED,
            headline = "Huawei nie wydaje kodów odblokowujących",
            methodName = "Brak oficjalnej metody",
            reasons = listOf("Usługę kodów zakończono w 2018 r. (modele wydane po 24.05.2018 nigdy jej nie dostały)."),
            alternative = "Jeśli masz kod uzyskany przed zamknięciem usługi, użyj „fastboot oem unlock KOD”. W innym wypadku zostaje ADB bez odblokowania."
        ),
        Brand.SONY to BrandPolicy(
            verdict = Verdict.CONDITIONAL,
            headline = "Oficjalny kod Sony dla wybranych modeli i wydań",
            methodName = "Kod z Sony Open Devices",
            reasons = listOf("Nie każde wydanie (np. operatorskie) pozwala na odblokowanie."),
            alternative = "Jeśli Twojego modelu nie ma na liście Sony, nie ma oficjalnej drogi.",
            steps = enableDeveloper + listOf(
                "Sprawdź w instrukcji Sony, czy Twoje wydanie pozwala na odblokowanie.",
                "Wygeneruj kod na stronie Open Devices (potrzebny IMEI).",
                "Uruchom bootloader i wpisz kod poprzedzony 0x."
            ),
            commands = listOf(
                Command("Uruchom ponownie do bootloadera", "adb reboot bootloader"),
                Command("Odblokuj (USUWA DANE); zastąp KOD", "fastboot oem unlock 0xKOD")
            ),
            components = listOf(
                Component("Sony Open Devices", "Oficjalna instrukcja i kody.", "https://opendevices.sony.net/aosp-on-xperia-open-devices/get-started/unlock-bootloader/"),
                platformTools
            ),
            warnings = commonWarnings + "Na Xperiach można trwale utracić klucze DRM."
        ),
        Brand.REALME to BrandPolicy(
            verdict = Verdict.CONDITIONAL,
            headline = "Wymaga aplikacji Deep Testing; tylko wybrane modele i regiony",
            methodName = "Deep Testing + fastboot",
            reasons = listOf("Dostępność zależy od kodu RMX, regionu i wersji systemu."),
            alternative = "Gdy dla modelu nie ma Deep Testing, nie ma oficjalnej drogi.",
            steps = enableDeveloper + listOf(
                "Znajdź na oficjalnym forum Realme aplikację Deep Testing dla dokładnie Twojego modelu.",
                "Złóż wniosek i poczekaj na akceptację.",
                "Po akceptacji wykonaj polecenia poniżej."
            ),
            commands = rebootToFastboot + flashingUnlock,
            components = listOf(platformTools, aospDocs),
            warnings = commonWarnings + "Nie instaluj plików Deep Testing z nieznanych stron."
        ),
        Brand.INFINIX to BrandPolicy(
            verdict = Verdict.UNKNOWN,
            headline = "Brak potwierdzonego programu producenta",
            methodName = "Standardowy fastboot (niepotwierdzony przez Infinix)",
            reasons = listOf("Społeczność opisuje działanie fastboot na części modeli, ale zależy to od modelu i oprogramowania."),
            alternative = "Jeśli get_unlock_ability zwraca 0 lub polecenie nie istnieje, zapytaj serwis Infinix i nie używaj zamienników.",
            steps = enableDeveloper + "Sprawdź get_unlock_ability, zanim spróbujesz odblokować.",
            commands = rebootToFastboot + flashingUnlock,
            components = listOf(platformTools, aospDocs),
            warnings = commonWarnings
        ),
        Brand.OTHER to BrandPolicy(
            verdict = Verdict.UNKNOWN,
            headline = "Marka spoza bazy – nie da się potwierdzić obsługi",
            methodName = "Standard AOSP (jeśli producent na to pozwala)",
            reasons = listOf("Baza nie zawiera zweryfikowanych zasad dla tej marki."),
            alternative = "Zapytaj producenta o oficjalną procedurę. Polecenie get_unlock_ability niczego nie zmienia.",
            steps = enableDeveloper,
            commands = rebootToFastboot,
            components = listOf(platformTools, aospDocs),
            warnings = commonWarnings
        )
    )

    fun policyFor(brand: Brand): BrandPolicy = policies.getValue(brand)
}
