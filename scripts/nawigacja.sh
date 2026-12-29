# Wspólna kontrola nawigacji gestami; dołączana przez backup.sh, restore.sh i smoke.sh (wymaga zmiennej A).
# 2026-12-29: launcher Nothing, ustawiony na chwilę jako domyślny, pokazał ekran powitalny, który
# zablokował gesty „ekran główny” i „ostatnie” i oznaczył telefon jako nieskonfigurowany.

check_navigation() {
    nav_ok=0
    setup=$($A shell settings get secure user_setup_complete | tr -d '\r')
    if [ "$setup" != 1 ]; then
        echo "BŁĄD nawigacja: user_setup_complete=$setup (powinno być 1)." >&2
        nav_ok=1
    fi
    status=$($A shell dumpsys statusbar | tr -d '\r')
    case "$status" in
    *mDisabled1=*) ;;
    *)
        echo "BŁĄD nawigacja: nie udało się odczytać stanu gestów." >&2
        nav_ok=1
        ;;
    esac
    # Blokady systemui są normalne (np. ekran blokady); obca aplikacja nie ma powodu ich trzymać.
    records=$(echo "$status" | sed -n 's/.* what1=\(0x[0-9a-fA-F]*\) .* pkg=\([^ ]*\).*/\1 \2/p')
    while read -r flags pkg; do
        [ -n "$flags" ] || continue
        [ "$pkg" != com.android.systemui ] || continue
        # 0x200000 ekran główny, 0x400000 wstecz, 0x1000000 ostatnie aplikacje.
        if [ $((flags & 0x1600000)) != 0 ]; then
            echo "BŁĄD nawigacja: $pkg blokuje gesty ($flags)." >&2
            nav_ok=1
        fi
    done <<EOF
$records
EOF
    [ "$nav_ok" != 0 ] || echo "OK   nawigacja: ekran główny, wstecz i ostatnie odblokowane"
    return "$nav_ok"
}
