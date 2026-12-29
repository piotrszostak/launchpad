# Plan

Kierunek i stan kroków. Zakres funkcji jest w `IDEAS.md`, powody wyborów w `docs/decyzje.md`, historia w gicie.

## Etapy

- **0 Zaplecze** (budowanie, bramka, kopie, smoke): zrobiony
- **1 Analiza kodu i pomiary** (`ARCHITECTURE.md`): zrobiony
- **2 Wywiad i zakres funkcji** (`IDEAS.md`): zrobiony
- **4 Funkcje „must”**: zrobione przed Etapem 3 (decyzja z 2026-12-27)
- **3 Próba Compose**: zrobiona, wybrane B: zostają widoki
- **Porządkowanie na ViewModel i StateFlow**: zrobione 2026-12-28, kroki niżej
- **Usunięcie czasu ekranu i kolumny ostatnich aplikacji** (`IDEAS.md` nr 8): zrobione 2026-12-28
- **4 Funkcje „później”**: zakończone 2026-12-28 (synchronizacja zrobiona, historia schowka odrzucona)
- **5 Pierwsze wydanie** (numer wersji, ikona, klucz, tag): zrobione 2026-12-29 (`launchpad-v1.0.0`)

## Etap 5, pierwsze wydanie

Cel: pierwsza własna wersja z tagiem, podpisana kluczem właściciela, sprawdzona jako release.

| # | Krok | Stan |
|---|---|---|
| 1 | Release z R8 buduje się i daje się podpisać (próbnie kluczem debug) | zrobiony 2026-12-29: 2,9 MB |
| 2 | Kopia do pliku i przywracanie sprawdzane w bramce na prawdziwym ekranie ustawień | zrobiony 2026-12-29 (`BackupScreenTest`) |
| 3 | Próbny release na telefonie: start, gesty, notatka, ustawienia, kopia i przywracanie, czcionka 1,5 | zrobiony 2026-12-29 na kluczu testowym: wszystko działa, bez awarii; znaleziony błąd (powrót z listy dopiero trzecim „Wstecz”) poprawiony tego samego dnia i sprawdzony na telefonie |
| 4 | Numer wersji: `1.0.0` (kod 27), tag `launchpad-v1.0.0` | zrobiony 2026-12-29 |
| 5 | Docelowa ikona | zrobiony 2026-12-29: rakieta z Maki (CC0) |
| 6 | Klucz release | zrobiony 2026-12-29: `~/.local/share/launchpad/launchpad.p12`, dane w `~/.gradle/gradle.properties` |
| 7 | Test właściwej wersji i tag | zrobiony 2026-12-29: APK z `ccfe7a4`, podpis `CN=launchpad`, test na telefonie OK, tag `launchpad-v1.0.0` |

## Etap 3, próba Compose (zakończony)

Cel: na jednym ekranie (ustawienia) sprawdzić, ile Compose kosztuje, i dopiero wtedy zdecydować o reszcie. Gałąź `compose-spike`, bez scalania do `main`.

| # | Krok | Stan |
|---|---|---|
| 1 | Progi: zimny start +15%, APK +2 MB, pamięć +15% | zrobiony: potwierdzone 2026-12-28 |
| 2 | Biblioteki Compose | zrobiony: wybrane 2026-12-28 (`docs/decyzje.md`) |
| 3 | Nowy pomiar wyjściowy na obecnym `main` (`ARCHITECTURE.md`) | zrobiony 2026-12-28 |
| 4 | Ustawienia w Compose, wygląd i działanie bez zmian | zrobiony 2026-12-28 (`983b718`) |
| 5 | Te same pomiary po zmianie i porównanie z progami | zrobiony 2026-12-28: progi zachowane (start +2%, APK +0,70 MB, pamięć +1% do +5%), tabela w `ARCHITECTURE.md` |
| 6 | Wybór: A migracja ekran po ekranie albo B zostają widoki z ViewModelami i StateFlow | zrobiony 2026-12-28: wybrane B (`docs/decyzje.md`) |

## Porządkowanie na ViewModel i StateFlow

Cel: dane ekranów w jednym wzorze i synchronizacja notatki poza głównym wątkiem. Wygląd i działanie bez zmian. `Prefs`, format danych, edytor Markdown, gesty i ekran ustawień zostają.

| # | Krok | Stan |
|---|---|---|
| 1 | Lista aplikacji: jeden wspólny stan | zrobiony 2026-12-28 |
| 2 | Ekran główny na StateFlow | zrobiony 2026-12-28 |
| 3 | Notatka: własny ViewModel, synchronizacja w tle | zrobiony 2026-12-28 |
| 4 | Bez LiveData i `lifecycle-extensions` | zrobiony 2026-12-28 |
| 5 | Pełny test na telefonie i pomiar | zrobiony 2026-12-28, tabela w `ARCHITECTURE.md` |

## Drobne sprawy poza etapem

Każda zmiana w aplikacji wymaga smoke na telefonie.

| Sprawa | Stan |
|---|---|
| Budowanie ze świeżego klonu bez `debug.keystore` | zrobione 2026-12-28 |
| Polski napis „Ukrytych aplikacji” → „Ukryte aplikacje” | zrobione 2026-12-28 |
| Porządki w kodzie | zrobione 2026-12-28 |
