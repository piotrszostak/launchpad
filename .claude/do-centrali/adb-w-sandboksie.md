---
rodzaj: skill
skill: hook-adb-w-sandboksie
cel: wzór
dlaczego: Komenda adb w złożonej postaci trafia do sandboksa i nie widzi telefonu; sama zasada w CLAUDE.md nie wystarczyła (5 błędów w 5 sesjach po jej zapisaniu).
---

To opis automatu do zbudowania w centrali, a nie gotowy skill. Rodzaj „skill” jest tu tylko po to, żeby edytor pokazał opis. Fragmentu JSON ustawień jeszcze nie ma, bo wskazywałby na nieistniejący skrypt.

## Problem

Wyjątek `adb *` w `sandbox.excludedCommands` wypuszcza poza sandbox tylko proste `adb …`. Z przekierowaniem, z `$(…)` albo z wnętrza skryptu adb działa w sandboksie z własną siecią, startuje własny serwer („daemon not running; starting now”) i nie widzi telefonu.

## Co zbudować

Hook `PreToolUse` dla Basha obok `blokada-gita.js`, z takim samym sposobem odmowy (`permissionDecision: deny` z powodem). Zatrzymuje adb w postaci, która trafi do sandboksa, a w powodzie podaje poprawną:

- proste `adb …` w osobnym wywołaniu;
- wynik zapisany do pliku narzędziem Write;
- dłuższy scenariusz wgrany przez `adb push` i uruchomiony przez `adb -s <serial> shell sh <plik>`.

## Kroki

1. Na podłączonym telefonie albo emulatorze sprawdź, które postacie naprawdę zawodzą: `>`, `2>&1`, `$(…)`, potok, `&&`, `;`, zmienna przed komendą.
2. Hook blokuje tylko te, które zawiodły. Znaki w cudzysłowie po `adb shell` wykonuje telefon, więc nie są powodem blokady.
3. Przepuszcza skrypty z `excludedCommands` (np. `sh scripts/smoke.sh <serial>`) i samo słowo „adb” w tekście albo w szukaniu.
4. Dopisz hook do ustawień wzoru i do mapy konfiguracji. `blokada-gita.js` ma działać tak jak dotąd.

Uwaga dla edytora: przyczyna wynika z treści błędu i znanej pułapki, a nie z podglądu samych komend, dlatego krok 1 jest konieczny.

Sprawdzenie: test hooka ma po jednym przypadku każdej blokowanej i przepuszczanej postaci; na urządzeniu proste `adb devices` przechodzi, a zawodna postać dostaje odmowę z podpowiedzią.
