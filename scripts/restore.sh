#!/bin/sh
# Przywraca dane forka (debug) i stan telefonu z kopii zrobionej przez scripts/backup.sh.
# Użycie: sh scripts/restore.sh <serial> <katalog-kopii>
# Przed uruchomieniem zbuduj aktualną wersję: sh narzedzia/gradle.sh assembleDebug
set -eu

SERIAL="${1:?Podaj serial urządzenia (adb devices)}"
DIR="${2:?Podaj katalog kopii, np. .kopie/2026-12-25_101815}"
PKG="app.launchpad.launcher.debug"
APK="app/build/outputs/apk/debug/app-debug.apk"
A="adb -s $SERIAL"
STATE="$DIR/stan-systemu.txt"
. scripts/nawigacja.sh

if [ "$($A get-state 2>/dev/null)" != "device" ]; then
    echo "BŁĄD: urządzenie $SERIAL niedostępne dla adb." >&2
    exit 1
fi
[ -f "$STATE" ] || {
    echo "BŁĄD: brak $STATE" >&2
    exit 1
}

value() {
    sed -n "s/^$1=//p" "$STATE"
}

home=$(value home)
[ -n "$home" ] || {
    echo "BŁĄD: w $STATE nie ma domyślnego launchera." >&2
    exit 1
}

# Gdy fork jest launcherem, system wznowi go po force-stop i nadpisze przywracane dane,
# więc na czas przywracania domyślny musi być inny launcher. Tylko doinstalowany (-3): launcher
# producenta uruchamia ekran powitalny, który blokuje gesty nawigacji.
temp_home="$home"
if [ "$home" = "$PKG" ]; then
    installed=$($A shell pm list packages -3 | tr -d '\r' | sed 's/^package://')
    temp_home=$($A shell cmd package query-activities --brief \
        -a android.intent.action.MAIN -c android.intent.category.HOME |
        tr -d '\r' | sed -n 's|^ *\([A-Za-z0-9_.]*\)/.*|\1|p' |
        grep -vxF "$PKG" | grep -xF "$installed" | head -n 1) || true
    [ -n "$temp_home" ] || {
        echo "BŁĄD: na telefonie nie ma innego doinstalowanego launchera niż fork; danych nie ruszam." >&2
        exit 1
    }
    echo "Na czas przywracania domyślny launcher: $temp_home"
fi
$A shell cmd role add-role-holder android.app.role.HOME "$temp_home"
if [ "$($A shell cmd role get-role-holders android.app.role.HOME)" != "$temp_home" ]; then
    echo "BŁĄD: nie udało się ustawić launchera $temp_home; danych nie ruszam." >&2
    exit 1
fi

if [ -f "$DIR/main.tar" ] || ls "$DIR"/user-*.tar >/dev/null 2>&1; then
    $A install -r "$APK"
    $A shell am force-stop "$PKG"
fi

restore_user() {
    user="$1"
    tarfile="$2"
    if [ "$user" = 0 ]; then
        $A shell pm clear "$PKG"
        $A exec-in run-as "$PKG" tar -xf - <"$tarfile"
    else
        $A shell pm clear --user "$user" "$PKG"
        $A exec-in run-as --user "$user" "$PKG" tar -xf - <"$tarfile"
    fi
    $A shell am force-stop --user "$user" "$PKG"
    echo "Użytkownik $user: przywrócono $tarfile"
}

[ -f "$DIR/main.tar" ] && restore_user 0 "$DIR/main.tar"
for tarfile in "$DIR"/user-*.tar; do
    [ -f "$tarfile" ] || continue
    user=$(basename "$tarfile" .tar | sed 's/^user-//')
    restore_user "$user" "$tarfile"
done

services=$(value accessibility_services)
if [ "$services" = "null" ]; then
    $A shell settings delete secure enabled_accessibility_services
else
    $A shell settings put secure enabled_accessibility_services "'$services'"
fi
$A shell settings put secure accessibility_enabled "$(value accessibility_enabled)"
$A shell settings put system accelerometer_rotation "$(value accelerometer_rotation)"
$A shell settings put system user_rotation "$(value user_rotation)"
$A shell settings put system font_scale "$(value font_scale)"
$A shell cmd uimode night "$(value night)"
$A shell cmd role add-role-holder android.app.role.HOME "$home"

# Sprawdzenie: obecny stan musi się zgadzać z zapisanym.
now="$DIR/stan-po-przywroceniu.txt"
{
    echo "home=$($A shell cmd role get-role-holders android.app.role.HOME)"
    echo "accessibility_services=$($A shell settings get secure enabled_accessibility_services)"
    echo "accessibility_enabled=$($A shell settings get secure accessibility_enabled)"
    echo "accelerometer_rotation=$($A shell settings get system accelerometer_rotation)"
    echo "user_rotation=$($A shell settings get system user_rotation)"
    echo "font_scale=$($A shell settings get system font_scale)"
    echo "night=$($A shell cmd uimode night | sed 's/^Night mode: //')"
} >"$now"
if ! diff "$STATE" "$now"; then
    echo "BŁĄD: stan telefonu różni się od zapisanego (wyżej różnice)." >&2
    exit 1
fi
check_navigation || exit 1
echo "Stan systemu przywrócony i zgodny z $STATE"
