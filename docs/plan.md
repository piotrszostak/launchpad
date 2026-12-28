# Plan

Kierunek i stan kroków. Zakres funkcji jest w `IDEAS.md`, powody wyborów w `docs/decyzje.md`, historia w gicie.

## Etapy

- **0 Zaplecze** (budowanie, bramka, kopie, smoke): zrobiony
- **1 Analiza kodu i pomiary** (`ARCHITECTURE.md`): zrobiony
- **2 Wywiad i zakres funkcji** (`IDEAS.md`): zrobiony
- **4 Funkcje „must”**: zrobione przed Etapem 3 (decyzja z 2026-12-27)
- **3 Próba Compose: teraz**
- **4 Funkcje „później”**: później
- **Pierwsze wydanie** (tag, numer wersji, ikona): później

## Teraz: Etap 3, próba Compose

Cel: na jednym ekranie (ustawienia) sprawdzić, ile Compose kosztuje, i dopiero wtedy zdecydować o reszcie. Gałąź `compose-spike`, bez scalania do `main`.

| # | Krok | Stan |
|---|---|---|
| 1 | Progi: zimny start +15%, APK +2 MB, pamięć +15% | zrobiony: potwierdzone 2026-12-28 |
| 2 | Biblioteki Compose | zrobiony: wybrane 2026-12-28 (`docs/decyzje.md`) |
| 3 | Nowy pomiar wyjściowy na obecnym `main` (`ARCHITECTURE.md`) | zrobiony 2026-12-28 |
| 4 | Ustawienia w Compose, wygląd i działanie bez zmian | wolny |
| 5 | Te same pomiary po zmianie i porównanie z progami | czeka na 4, telefon |
| 6 | Wybór: A migracja ekran po ekranie albo B zostają widoki z ViewModelami i StateFlow | czeka na 5: decyzja użytkownika |

## Drobne sprawy poza etapem

Każda zmiana w aplikacji wymaga smoke na telefonie.

| Sprawa | Stan |
|---|---|
| Budowanie ze świeżego klonu bez `debug.keystore` | zrobione 2026-12-28 |
| Polski napis „Ukrytych aplikacji” → „Ukryte aplikacje” | zrobione 2026-12-28 |
| Porządki w kodzie | zrobione 2026-12-28 |
| Numer wersji forka | odłożone przez użytkownika do pierwszego wydania |
| Docelowa ikona | czeka na użytkownika |
