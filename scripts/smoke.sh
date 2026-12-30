#!/bin/sh
# Smoke po commicie: instalacja forka (debug) jako aktualizacja, uruchomienie, ekran główny z notatką, logcat bez awarii.
# Użycie: sh scripts/smoke.sh <serial>
# Najpierw zbuduj w sandboksie: sh narzedzia/gradle.sh assembleDebug (skrypt sam nie buduje).
set -eu

SERIAL="${1:?Podaj serial urządzenia (adb devices)}"
PKG="app.launchpad.launcher.debug"
APK="app/build/outputs/apk/debug/app-debug.apk"
A="adb -s $SERIAL"
OUT=".kopie/smoke"
. scripts/nawigacja.sh

if [ "$($A get-state 2>/dev/null)" != "device" ]; then
    echo "BŁĄD: urządzenie $SERIAL niedostępne dla adb." >&2
    exit 1
fi
[ -f "$APK" ] || {
    echo "BŁĄD: brak $APK – zbuduj: sh narzedzia/gradle.sh assembleDebug" >&2
    exit 1
}
stale=$(find app/src/main app/build.gradle -newer "$APK" -type f | head -3)
if [ -n "$stale" ]; then
    echo "BŁĄD: APK starszy niż źródła (np. $stale) – zbuduj od nowa." >&2
    exit 1
fi

mkdir -p "$OUT"
fail=0

check_home() {
    label="$1"
    sleep 3
    $A shell uiautomator dump /sdcard/smoke.xml >/dev/null
    $A exec-out cat /sdcard/smoke.xml >"$OUT/$label.xml"
    # Po czystej instalacji fork prosi o rolę launchera i systemowe okno zasłania ekran; Wstecz je odrzuca.
    if grep -q 'package="[a-z.]*permissioncontroller"' "$OUT/$label.xml"; then
        $A shell input keyevent KEYCODE_BACK
        sleep 1
        $A shell uiautomator dump /sdcard/smoke.xml >/dev/null
        $A exec-out cat /sdcard/smoke.xml >"$OUT/$label.xml"
    fi
    $A shell rm /sdcard/smoke.xml
    for id in mainLayout scratchpad; do
        if grep -q "resource-id=\"$PKG:id/$id\"" "$OUT/$label.xml"; then
            echo "OK   $label: widać $id"
        else
            echo "BŁĄD $label: nie widać $id"
            fail=1
        fi
    done
}

$A install -r "$APK"
# Start w trakcie podmiany APK daje awarię z kodu Androida (GraphicsEnvironment), nie forka.
sleep 5
$A logcat -c
$A shell am start -W -n "$PKG/app.olauncher.MainActivity" >/dev/null
check_home "start"
# HOME wraca do domyślnego launchera; potem fork otwierany ponownie (ciepły powrót).
$A shell input keyevent KEYCODE_HOME
sleep 1
$A shell am start -W -n "$PKG/app.olauncher.MainActivity" >/dev/null
check_home "powrot"

$A logcat -d >"$OUT/logcat.txt"
# Linie D/I AndroidRuntime to start każdego narzędzia (np. uiautomator); awaria to E AndroidRuntime.
if grep -nE " E AndroidRuntime|FATAL|ANR in" "$OUT/logcat.txt" >"$OUT/awarie.txt"; then
    echo "BŁĄD logcat: awarie (pierwsze linie):"
    head -20 "$OUT/awarie.txt"
    fail=1
else
    echo "OK   logcat bez AndroidRuntime/FATAL/ANR"
fi

check_navigation || fail=1

if [ "$fail" != 0 ]; then
    echo "Smoke: BŁĄD (szczegóły w $OUT/)" >&2
    exit 1
fi
echo "Smoke: OK"
