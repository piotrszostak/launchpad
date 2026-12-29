#!/bin/sh
# Kopia danych forka (debug) i zapis stanu telefonu do .kopie/<data-godzina>/.
# Użycie: sh scripts/backup.sh <serial>
# Jeśli forka nie ma na telefonie, zapisuje tylko stan systemu.
set -eu

SERIAL="${1:?Podaj serial urządzenia (adb devices)}"
PKG="app.launchpad.launcher.debug"
DIR=".kopie/$(date +%Y-%m-%d_%H%M%S)"
A="adb -s $SERIAL"
. scripts/nawigacja.sh

# W sandboksie sesji agenta adb nie widzi telefonu; bez tego stan byłby pusty.
if [ "$($A get-state 2>/dev/null)" != "device" ]; then
    echo "BŁĄD: urządzenie $SERIAL niedostępne dla adb." >&2
    exit 1
fi

# Zepsuta nawigacja przed testem ma wyjść na jaw od razu, a nie zostać uznana za stan wyjściowy.
check_navigation || exit 1

mkdir -p "$DIR"

night=$($A shell cmd uimode night | sed 's/^Night mode: //')
{
    echo "home=$($A shell cmd role get-role-holders android.app.role.HOME)"
    echo "accessibility_services=$($A shell settings get secure enabled_accessibility_services)"
    echo "accessibility_enabled=$($A shell settings get secure accessibility_enabled)"
    echo "accelerometer_rotation=$($A shell settings get system accelerometer_rotation)"
    echo "user_rotation=$($A shell settings get system user_rotation)"
    echo "font_scale=$($A shell settings get system font_scale)"
    echo "night=$night"
} >"$DIR/stan-systemu.txt"
echo "Stan systemu: $DIR/stan-systemu.txt"

copy_user() {
    user="$1"
    out="$2"
    if ! $A shell pm list packages --user "$user" "$PKG" | grep -qx "package:$PKG"; then
        echo "Użytkownik $user: forka brak, pomijam."
        return 0
    fi
    if [ "$user" = 0 ]; then
        $A exec-out run-as "$PKG" tar -cf - . >"$out"
    else
        $A exec-out run-as --user "$user" "$PKG" tar -cf - . >"$out"
    fi
    entries=$(tar -tf "$out" | wc -l)
    if [ "$entries" -le 1 ]; then
        echo "BŁĄD: kopia $out jest pusta albo nieczytelna (wpisów: $entries)." >&2
        echo "Komunikat run-as może być w środku: $(head -c 200 "$out")" >&2
        exit 1
    fi
    echo "Użytkownik $user: $out ($entries wpisów)"
}

copy_user 0 "$DIR/main.tar"
for user in $($A shell pm list users | sed -n 's/.*UserInfo{\([0-9]*\):.*/\1/p'); do
    [ "$user" = 0 ] && continue
    copy_user "$user" "$DIR/user-$user.tar"
done

echo "$DIR"
