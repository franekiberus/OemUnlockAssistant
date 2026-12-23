#!/usr/bin/env bash
# Tylko odczyt: pokazuje przez ADB dane, których zwykła aplikacja może nie widzieć.
set -u

command -v adb >/dev/null || { echo "Brak adb. Zainstaluj Android Platform-Tools."; exit 1; }
adb get-state >/dev/null 2>&1 || { echo "Brak urządzenia. Włącz debugowanie USB i zaakceptuj klucz na telefonie."; exit 1; }

for prop in ro.product.manufacturer ro.product.model ro.product.device \
  ro.build.version.release ro.build.version.incremental \
  ro.oem_unlock_supported sys.oem_unlock_allowed \
  ro.boot.flash.locked ro.boot.verifiedbootstate; do
  value="$(adb shell getprop "$prop" | tr -d '\r')"
  printf '%-32s %s\n' "$prop" "${value:-(brak)}"
done

cat <<'TXT'

ro.oem_unlock_supported: 1 = sprzęt/oprogramowanie obsługuje odblokowanie
sys.oem_unlock_allowed:  1 = przełącznik „Zdjęcie blokady OEM” włączony
ro.boot.flash.locked:    1 = zablokowany, 0 = odblokowany
TXT
