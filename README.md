# OEM Unlock Assistant

Aplikacja Android (Kotlin, min. Android 8.0), która pomaga przygotować telefon do
**oficjalnego** odblokowania bootloadera. Sama niczego nie odblokowuje i nie modyfikuje:
Android nie daje zwykłym aplikacjom takiej możliwości.

## Jak zbudować APK

Gotowy plik APK **nie jest dołączony** i kod warstwy Android nie był jeszcze kompilowany.

**Android Studio:** `File → Open` → ten folder → poczekaj na synchronizację →
`Build → Build APK(s)`. Wynik: `app/build/outputs/apk/debug/app-debug.apk`.

**Bez komputera (GitHub Actions):** utwórz repozytorium i wgraj całą zawartość folderu
(także ukryty `.github`). Zakładka `Actions → Build APK`, po zakończeniu pobierz artefakt
`OemUnlockAssistant-debug` (ZIP z plikiem APK).

**Terminal:** `./gradlew testDebugUnitTest assembleDebug` (JDK 17+, Android SDK 35).

## Architektura

```
ui/       MainActivity → AnalysisActivity → ResultActivity (XML + animacje)
device/   DeviceInspector (dane telefonu), AttestationReader (Keystore)
domain/   Models, CompatibilityEngine, AttestationParser   ← czysty Kotlin, testowany
domain/catalog/  BrandCatalog (zasady marek), ModelCatalog (modele)
```

Zależności płyną w dół: `ui → device → domain`. `domain` nie zna Androida.

**Nowy model:** wpis w `ModelCatalog`.
**Nowa marka:** wartość w `Brand` (+ reguła w `Brand.detect`) i `BrandPolicy` w `BrandCatalog`.

## Wykrywanie

| Co | Skąd | Pewność |
|---|---|---|
| marka, model, Android | `Build`, `getprop` | wysoka |
| One UI | `SEM_PLATFORM_INT` | wysoka na Samsungach |
| bootloader | sprzętowa atestacja klucza, potem `ro.boot.*` | zwykle wysoka; na zmodyfikowanym systemie może być sfałszowana |
| przełącznik OEM | odpowiedź użytkownika | aplikacja nie może go odczytać |

`tools/check_device.sh` odczytuje dodatkowe właściwości przez ADB z komputera.

## Uprawnienia

Brak. Aplikacja nie łączy się z internetem (linki otwiera przeglądarka) i nie wysyła danych.

## Ograniczenia

- Zasady producentów sprawdzono 24.12.2026 i częściowo pochodzą z serwisów zewnętrznych.
  Szybko się zmieniają.
- Nazwy handlowe rozpoznawane są dla Pixeli i wybranych Samsungów; dla reszty aplikacja
  pokazuje nazwę lub kod podany przez system.
- Brak exploitów i obchodzenia zabezpieczeń. Temp root tylko jako informacja dla wybranych Pixeli.
