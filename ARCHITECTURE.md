# Budowa aplikacji

Stan z 2026-12-27 (Scratchpad 2026.12.3, `8e50298`, plus zmiany forka). Ścieżki względem `app/src/main/java/app/olauncher/`.

## W skrócie

Jeden moduł Gradle, jedna aktywność, cztery ekrany (fragmenty) i układy XML. Wspólny `MainViewModel` trzyma listę aplikacji i sygnały między ekranami. Ustawienia i notatka leżą w dwóch plikach `SharedPreferences`; bazy danych nie ma. Aplikacja nie ma uprawnienia do internetu.

| Narzędzie | Wersja |
|---|---|
| Kotlin / Android Gradle Plugin / Gradle | 2.1.20 / 8.9.1 / 8.11.1 |
| JDK | 21 |
| minSdk / targetSdk / compileSdk | 24 / 35 / 35 |
| Biblioteki | AppCompat 1.7.0, Material 1.12.0, Navigation 2.9.0, RecyclerView 1.4.0, Lifecycle ViewModel 2.9.0, korutyny 1.9.0 |

## Ekrany i przejścia

```
MainActivity (nav_graph.xml)
└─ HomeFragment ── przesunięcie w górę ──> AppDrawerFragment
        └──────── przytrzymanie ─────────> SettingsFragment ──> ClockAppearanceFragment, NoteToolsFragment
                                                   └──────────> AppDrawerFragment (ukryte, wybór aplikacji)
```

| Ekran | Plik (linie) | Co robi |
|---|---|---|
| Główny | `ui/HomeFragment.kt` (1410) | notatka, zegar, data, bateria, czas ekranu, widżet, do 14 aplikacji (dopasowanie do wysokości: `helper/HomeGrid.kt`), gesty, pasek nad klawiaturą (przyciski: `helper/NoteTools.kt`, cofanie: `helper/NoteHistory.kt`) |
| Lista aplikacji | `ui/AppDrawerFragment.kt` (536), `AppDrawerAdapter.kt` (449) | wyszukiwanie, uruchamianie, zmiana nazwy, ukrywanie, odinstalowanie, wybór aplikacji do miejsca lub gestu |
| Ustawienia | `ui/SettingsFragment.kt` (1036) | wszystkie opcje, kopia i przywracanie, folder synchronizacji, widżet |
| Wygląd zegara | `ui/ClockAppearanceFragment.kt` (187) | font, rozmiar, odstępy i format zegara oraz daty |
| Przyciski paska | `ui/NoteToolsFragment.kt` | włączanie i kolejność przycisków paska nad klawiaturą |

- Lista aplikacji służy też do wybierania. Tryb podaje liczba `FLAG` w argumentach (`data/Constants.kt`): 100 uruchamianie, 101 ukryte, 1–8 i 209–215 miejsca na ekranie głównym, 11–15 gesty, zegar, kalendarz, czas ekranu.
- `MainActivity.backToHomeScreen()` wraca na ekran główny przy każdym wyjściu z aplikacji. Wyjątki: `isPickingDocument` (wybór pliku, folderu, widżetu) i `isPrivateSpaceToggling`.
- `restartLauncherOrCheckTheme()` tworzy ekran od nowa, gdy od ostatniego razu minęły 4 godziny, i czyści przy tym pamięć podręczną.
- `PinItemActivity` przyjmuje przypinane skróty. `FakeHomeActivity`, zwykle wyłączona, wymusza systemowy wybór launchera.

## Dane

| Plik preferencji | Zawartość | Kopia w chmurze |
|---|---|---|
| `app.scratchpad.launcher` | ustawienia, aplikacje na ekranie, ukryte, nazwy nadane przez użytkownika | tak |
| `app.scratchpad.launcher.scratchpad` | notatka, folder i stan synchronizacji | wykluczona (`xml/backup_rules.xml`, `data_extraction_rules.xml`) |

- Dostęp tylko przez `data/Prefs.kt`: każde pole czyta i zapisuje preferencje wprost, bez powiadamiania o zmianach. Nazw plików nie zmieniać (dane i wyjątek z kopii w chmurze).
- Miejsce aplikacji to numer 1–15 (ekran pokazuje 1–14); klucze `APP_NAME_n`, `APP_PACKAGE_n`, `APP_USER_n` i podobne. Nazwa nadana aplikacji ma za klucz sam identyfikator pakietu.
- **Notatka:** jedna. Zapis 300 ms po ostatnim znaku oraz przy wyjściu z ekranu.
- **Synchronizacja** (`helper/ScratchpadSync.kt`, `NoteSync.kt`): jeden `scratchpad.md` w folderze wybranym przez użytkownika, scalanie trójstronne. Folder nie zgłasza zmian, więc ekran główny sprawdza go co 3 s.
- **Kopia do pliku** (`helper/Backup.kt`): JSON z typem przy każdej wartości; bez folderu synchronizacji.

## Lista aplikacji i profile

`helper/Utils.kt: getAppsList()` pyta system (`LauncherApps`) o aplikacje każdego profilu, dokłada przypięte skróty, stosuje nadane nazwy, odrzuca ukryte i sortuje. Lista ładuje się od nowa przy każdym powrocie do aplikacji; pamięci podręcznej ani nasłuchu instalacji nie ma.

- **Profil służbowy i klony aplikacji** są na wspólnej liście. Profil zapisany jest jako tekst `UserHandle{n}`; nieznany zamienia się po cichu na główny.
- **Przestrzeń prywatna** (Android 15+) ma osobny nagłówek i listę na dole; blokowanie i odblokowanie przez system.
- **Wyszukiwanie** pomija znaki diakrytyczne i odstępy. Jeden wynik uruchamia się sam (można wyłączyć). `!` na początku otwiera DuckDuckGo w przeglądarce.

## Gesty

| Gest | Działanie |
|---|---|
| w górę | lista aplikacji |
| w dół | powiadomienia albo wyszukiwarka |
| w bok | wybrana aplikacja albo ostatnie aplikacje |
| dwukrotne stuknięcie | blokada ekranu (gdy włączona) |
| przytrzymanie | ustawienia; na aplikacji, zegarze i dacie wybór aplikacji |
| szczypanie na notatce | rozmiar tekstu |

Gesty obsługują trzy osobne miejsca z progiem 100 pikseli: `listener/OnSwipeTouchListener.kt` (tło), `listener/ViewSwipeTouchListener.kt` (elementy) i detektor notatki w `HomeFragment.initScratchpad()`. Notatka oddaje gest tylko wtedy, gdy nie jest edytowana i nie może się dalej przewinąć. `ui/WidgetFrame.kt` przejmuje przesunięcie w dół nad widżetem.

## Uprawnienia i usługi

| Uprawnienie lub usługa | Po co |
|---|---|
| `QUERY_ALL_PACKAGES` | lista aplikacji |
| `ACCESS_HIDDEN_PROFILES` | przestrzeń prywatna |
| `PACKAGE_USAGE_STATS` (zgoda w ustawieniach systemu) | czas ekranu, ostatnio używane aplikacje |
| `EXPAND_STATUS_BAR` | rozwijanie powiadomień (przez ukryte API) |
| `REQUEST_DELETE_PACKAGES`, `SET_ALARM` | odinstalowanie, otwarcie alarmów |
| `MyAccessibilityService` (domyślnie wyłączona, osobny proces) | blokada ekranu od Androida 9 |
| `DeviceAdmin` | blokada ekranu do Androida 8.1 |

Blokada od Androida 9: ekran główny „klika” niewidoczny element, usługa rozpoznaje go po opisie i blokuje telefon.

## Co Scratchpad zmienił względem Olaunchera 6.7.19

Porównanie kodu `79ceb6d` (Olauncher) z `8e50298`; historie gita nie są połączone.

- **Usunięte:** codzienna tapeta (z WorkManagerem oraz uprawnieniami `INTERNET` i `SET_WALLPAPER`), promocja wersji Pro, prośby o ocenę, udostępnienie i wsparcie, linki do innych aplikacji i sieci społecznościowych autora.
- **Uproszczone:** liczenie czasu ekranu (jeden plik zamiast czterech).
- **Dodane:** notatka z Markdownem, strony (usunięte w forku), synchronizacja, kopia do pliku, widżet, ostatnio używane aplikacje, ikony, wygląd zegara, układ 1–3 kolumn (w forku 1–2), kategorie emoji.
- „Przycisk ekranu głównego pokazuje ostatnie aplikacje” był wyłączony już w Olauncherze; został zakomentowany kod.

## Testy

Testy jednostkowe obejmują czystą logikę: Markdown, scalanie notatki, kopię, miejsca aplikacji, czas ekranu, ostatnie aplikacje. Ekrany, `Prefs`, lista aplikacji i gesty nie mają testów; sprawdza je tylko telefon (`scripts/smoke.sh`).

## Słabe miejsca zauważone przy analizie

Z czytania kodu, niczego nie poprawiano:

1. **Synchronizacja działa w głównym wątku.** `HomeFragment.syncNote()` czyta i zapisuje plik tam, gdzie rysuje się ekran, także co 3 s. Wolny folder może przyciąć ekran. Dotyczy tylko włączonej synchronizacji.
2. **Błąd synchronizacji jest niewidoczny.** `ScratchpadSync.sync()` połyka każdy wyjątek; po utracie dostępu do folderu notatka przestaje się synchronizować bez komunikatu.
3. **Przenoszenie bardzo starej listy ukrytych aplikacji** (`upgradeHiddenApps`) skleja pakiet z profilem bez `|`, więc ukryte aplikacje wróciłyby na listę. Dotyczy tylko danych sprzed obsługi profili.
4. **Martwy kod:** `homeBottomAlignment` nigdy nie dostaje `true`, `DrawerCharacterModel` nie jest używany, zostały liczniki próśb o ocenę.
5. **Przytrzymanie** liczy czas w `GlobalScope`, więc może zadziałać po zniknięciu ekranu; na ekranie głównym chroni przed tym `try/catch`.

## Trudne miejsca dla Compose

Compose to nowszy sposób budowania ekranów Androida; dziś aplikacja go nie używa.

| Miejsce | Trudność | Dlaczego |
|---|---|---|
| Edytor notatki (`MarkdownEditText`, `MarkdownStyler`) | duża | ukrywanie znaczników, pola wyboru i linki rysują klasy `Span`, których pola tekstowe Compose nie przyjmują; realnie zostaje jako `AndroidView` |
| Gesty notatki i klawiatura | duża | przewijanie, edycja, szczypanie i animacja klawiatury zależą od siebie i od kolejności zdarzeń |
| Widżet systemowy | średnia | `AppWidgetHostView` to zwykły widok, zostaje w `AndroidView` |
| Lista aplikacji | średnia | filtr, automatyczne uruchamianie i edycja nazwy siedzą w adapterze; logikę trzeba najpierw wydzielić |
| Zegar dopasowany do szerokości | średnia | własny pomiar na `TextClock` |
| `Prefs` bez powiadomień | średnia | Compose odświeża się po zmianie stanu, więc potrzebna warstwa ze `StateFlow` |
| Ustawienia i wygląd zegara | mała | proste wiersze i suwaki; dobry pierwszy kandydat, zgodny z planem Etapu 3 |

## Pomiary wyjściowe

2026-12-27, wersja release z R8, telefon A059 (Android 17), świeża instalacja z pustą notatką, bez synchronizacji i widżetu.

| Co | Wynik |
|---|---|
| Rozmiar APK | 2 880 870 B bez podpisu (2,75 MB); 2 959 945 B z podpisem testowym |
| Zimny start | mediana 164 ms (10 prób, 159–173 ms) |
| Pamięć (PSS) po 8 s | mediana 146 MB (3 próby, 144–146 MB) |

Jak powtórzyć, żeby wyniki dało się porównać:

- Release ma inny identyfikator niż debug, więc instaluje się obok i nie trzeba odinstalowywać wersji debug.
- Podpis: `zipalign -P 16 4`, potem `apksigner -JDjava.io.tmpdir=$TMPDIR sign --ks debug.keystore …`.
- Instalacja z `--no-incremental`; stan kompilacji na telefonie `verify`.
- Pierwsze uruchomienie pokazuje systemowe okno wyboru launchera: zamknąć przyciskiem Wstecz i nie liczyć.
- Start: 10 razy `am force-stop`, 2 s przerwy, `am start -W`, wartość `TotalTime`. Pamięć: `dumpsys meminfo`, `TOTAL PSS`.
