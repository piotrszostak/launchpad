# Pomysły

Wynik wywiadu z właścicielem (Etap 2, 2026-12-27) i słabych miejsc z `ARCHITECTURE.md`. Kolejność w „Must” to kolejność budowania. Trudność to ocena z czytania kodu.

| # | Pomysł | Ważność | Trudność | Wymaga Compose |
|---|---|---|---|---|
| 1 | Gest: ostatnie aplikacje | zrobione 2026-12-27 | mała | nie |
| 2 | Strefa aplikacji: wysokość i liczba | zrobione 2026-12-27 | średnia | nie |
| 3 | Pasek nad klawiaturą od nowa | zrobione 2026-12-27 | średnia/duża | nie |
| 7 | Jedna strona startowa i jeden scratchpad | zrobione 2026-12-27 | średnia | nie |
| 8 | Usunąć czas ekranu i kolumnę ostatnich aplikacji | zrobione 2026-12-28 | mała/średnia | nie |
| 4 | Synchronizacja: widoczne błędy | zrobione 2026-12-28 | średnia | nie |
| 5 | Schowek z historią na pasku | odrzucone 2026-12-28 | średnia | nie |
| 6 | Porządki w kodzie | zrobione 2026-12-28 | mała | nie |
| 9 | Własne czcionki notatki | później (2026-12-29) | średnia | nie |

Wygląd poza punktami 2 i 3 zostaje bez zmian.

## Must

### 1. Gest: ostatnie aplikacje
- Nowa pozycja „Ostatnie aplikacje” do wyboru przy przesunięciu w lewo i w prawo, obok aplikacji z telefonu. Przesunięcie w dół bez zmian.
- Otwiera systemowy ekran ostatnich aplikacji. Wymaga usługi dostępności launchera, tej samej, która blokuje ekran; gdy jest wyłączona, launcher musi o tym powiedzieć.
- Gest w bok działa wszędzie na ekranie głównym, bo stron już nie ma (p. 7).
- Pozostałość po Olauncherze (zakomentowany kod przycisku ekranu głównego) pokazuje sposób; samego przycisku nie przywracamy.

### 2. Strefa aplikacji
- Suwak wysokości w ustawieniach: automatycznie albo 30–70% ekranu dla zegara i aplikacji razem; notatka zajmuje resztę.
- Najwyżej 2 kolumny i 14 aplikacji (dziś 8). Układ 3 kolumn znika z ustawień.
- Gdy jest za ciasno: najpierw mniejsze odstępy, potem mniej widocznych aplikacji. Przypisania niewidocznych aplikacji nie giną.
- Format danych bez zmian: jest 15 miejsc. Zapisane 3 kolumny widać jako 2; 15. aplikacja zostaje w danych, ale jej nie widać.

### 3. Pasek nad klawiaturą
- Zaprojektowany od nowa: jeden rząd przewijany w bok, bez przycisku „Gotowe” (z notatki wychodzi Wstecz).
- Zostają: pole wyboru, lista, pogrubienie, kursywa, link, wcięcie w obie strony, czyszczenie zrobionych.
- Nowe: cofnij, wiersz w górę, wiersz w dół, usuń wiersz, wklej.
- Znikają przyciski: przekreślenie, podkreślenie, wyróżnienie (`==`), kod, nagłówek. Te znaczniki wpisane ręcznie dalej działają.
- Osobny ekran w ustawieniach: włączanie przycisków i przeciąganie kolejności.
- Wzory: Obsidian i mindme (projekt właściciela). Przed budową szkic wyglądu.

### 7. Jedna strona startowa i jeden scratchpad
- Decyzja właściciela z 2026-12-27: bez kilku stron aplikacji i bez kilku stron notatki. Znikają z ustawień, a gest w bok nie zmienia już stron.
- Danych z dalszych stron nie przenosimy (decyzja właściciela z 2026-12-27).

## Następne

### 8. Usunąć czas ekranu i kolumnę ostatnich aplikacji
- Decyzja właściciela z 2026-12-28: nie będzie ich używał, więc znikają razem z wymaganą zgodą.
- Znikają: czas ekranu na ekranie głównym, kolumna „Ostatnie aplikacje”, ich wiersze w ustawieniach, wybór aplikacji otwieranej z czasu ekranu, okno z prośbą o zgodę i uprawnienie `PACKAGE_USAGE_STATS`.
- Zostaje gest w bok „Ostatnie aplikacje” (p. 1): otwiera ekran systemu przez usługę dostępności i tej zgody nie potrzebuje.
- Stare wartości w danych i kopiach zostają i są pomijane; dawne kopie muszą się dalej wczytywać.

## Później

### 4. Synchronizacja notatki
Właściciel używa Syncthinga i nie widzi problemów, dlatego nie „must”. Z analizy: błąd (np. utrata dostępu do folderu) był niewidoczny. Zrobione: wiersz „Folder synchronizacji” w ustawieniach pokazuje folder albo przyczynę błędu, dotknięcie błędu otwiera okno z naprawą (`docs/decyzje.md`).

### 5. Schowek z historią
Odrzucony przez właściciela: wystarcza przycisk „Wklej”, który wkleja aktualnie skopiowany tekst (`docs/decyzje.md`). Android pozwala czytać schowek tylko, gdy launcher jest na ekranie; zapisywana historia mogłaby przechować skopiowane hasła.

### 9. Własne czcionki notatki
- Życzenie właściciela z 2026-12-29, do zrobienia później. Dziś notatka ma do wyboru trzy czcionki systemowe: bezszeryfową, szeryfową i maszynową.
- Do ustalenia przed budową: czy właściciel wczytuje własny plik czcionki z telefonu, czy wybiera z zestawu dołączonego do aplikacji (licencja zgodna z GPL-3.0).
