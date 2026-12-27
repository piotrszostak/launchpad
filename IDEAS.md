# Pomysły

Wynik wywiadu z właścicielem (Etap 2, 2026-12-27) i słabych miejsc z `ARCHITECTURE.md`. Kolejność w „Must” to kolejność budowania. Trudność to ocena z czytania kodu.

| # | Pomysł | Ważność | Trudność | Wymaga Compose |
|---|---|---|---|---|
| 1 | Gest: ostatnie aplikacje | must | mała | nie |
| 2 | Strefa aplikacji: wysokość i liczba | must | średnia | nie |
| 3 | Pasek nad klawiaturą od nowa | must | średnia/duża | nie |
| 7 | Jedna strona startowa i jeden scratchpad | must (kolejność do ustalenia) | średnia | nie |
| 4 | Synchronizacja: widoczne błędy, praca poza głównym wątkiem | później | średnia | nie |
| 5 | Schowek z historią na pasku | później | średnia | nie |
| 6 | Porządki w kodzie | później | mała | nie |

Wygląd poza punktami 2 i 3 zostaje bez zmian.

## Must

### 1. Gest: ostatnie aplikacje
- Nowa pozycja „Ostatnie aplikacje” do wyboru przy przesunięciu w lewo i w prawo, obok aplikacji z telefonu. Przesunięcie w dół bez zmian.
- Otwiera systemowy ekran ostatnich aplikacji. Wymaga usługi dostępności launchera, tej samej, która blokuje ekran; gdy jest wyłączona, launcher musi o tym powiedzieć.
- Strony notatki i aplikacji znikną (p. 7), więc gest w bok zadziała wszędzie. Do tego czasu przy kilku stronach zmienia stronę, a na zegarze i dacie otwiera ostatnie aplikacje.
- Pozostałość po Olauncherze (zakomentowany kod przycisku ekranu głównego) pokazuje sposób; samego przycisku nie przywracamy.

### 2. Strefa aplikacji
- Suwak wysokości w ustawieniach; notatka zajmuje resztę ekranu. Dokładny zakres do ustalenia przy budowie (w wywiadzie padło 20–70%).
- Najwyżej 2 kolumny i 14 aplikacji na stronę (dziś 8). Układ 3 kolumn znika z ustawień.
- Gdy jest za ciasno: najpierw mniejsze odstępy, potem mniej widocznych aplikacji. Przypisania niewidocznych aplikacji nie giną.
- Format danych bez zmian: strona ma już 15 miejsc. Do rozstrzygnięcia przy budowie: co widzi ktoś z zapisanymi 3 kolumnami i 15. aplikacją.

### 3. Pasek nad klawiaturą
- Zaprojektowany od nowa: jeden rząd przewijany w bok, bez przycisku „Gotowe” (z notatki wychodzi Wstecz).
- Zostają: pole wyboru, lista, pogrubienie, kursywa, link, wcięcie w obie strony, czyszczenie zrobionych.
- Nowe: cofnij, wiersz w górę, wiersz w dół, usuń wiersz, wklej.
- Znikają przyciski: przekreślenie, podkreślenie, wyróżnienie (`==`), kod, nagłówek. Te znaczniki wpisane ręcznie dalej działają.
- Osobny ekran w ustawieniach: włączanie przycisków i przeciąganie kolejności.
- Wzory: Obsidian i mindme (projekt właściciela). Przed budową szkic wyglądu.

### 7. Jedna strona startowa i jeden scratchpad
- Decyzja właściciela z 2026-12-27: bez kilku stron aplikacji i bez kilku stron notatki. Znikają z ustawień, a gest w bok nie zmienia już stron.
- Do ustalenia przed budową: co z tekstem i aplikacjami zapisanymi na dalszych stronach (stare dane nie mogą zniknąć bez śladu).

## Później

### 4. Synchronizacja notatki
Właściciel używa Syncthinga i nie widzi problemów, dlatego nie „must”. Z analizy: błąd (np. utrata dostępu do folderu) jest niewidoczny, a plik czyta i zapisuje główny wątek co 3 s.

### 5. Schowek z historią
Odłożony przez właściciela. Android pozwala czytać schowek tylko, gdy launcher jest na ekranie; zapisywana historia mogłaby przechować skopiowane hasła.

### 6. Porządki w kodzie
Martwy kod, przytrzymanie liczone w `GlobalScope`, przenoszenie bardzo starej listy ukrytych aplikacji (`ARCHITECTURE.md`, słabe miejsca 3–5).
