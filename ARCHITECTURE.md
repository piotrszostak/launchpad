# Budowa aplikacji

Stan z 2026-12-28 (Scratchpad 2026.12.3, `8e50298`, plus zmiany forka). Ścieżki względem `app/src/main/java/app/olauncher/`.

## W skrócie

Jeden moduł Gradle, jedna aktywność, pięć ekranów (fragmenty) i układy XML. Wspólny `MainViewModel` trzyma listę aplikacji, dane ekranu głównego i polecenia ekranów dla aktywności, `NoteViewModel` notatkę (niżej: Stan ekranów). Ustawienia i notatka leżą w dwóch plikach `SharedPreferences`; bazy danych nie ma. Aplikacja nie ma uprawnienia do internetu.

| Narzędzie | Wersja |
|---|---|
| Kotlin / Android Gradle Plugin / Gradle | 2.1.20 / 8.9.1 / 8.11.1 |
| JDK | 21 |
| minSdk / targetSdk / compileSdk | 24 / 35 / 35 |
| Biblioteki | AppCompat 1.7.0, Material 1.12.0, Navigation 2.9.0, RecyclerView 1.4.0, Lifecycle (ViewModel, Runtime) 2.9.0, korutyny 1.9.0 |

## Ekrany i przejścia

```
MainActivity (nav_graph.xml)
└─ HomeFragment ── przesunięcie w górę ──> AppDrawerFragment
        └──────── przytrzymanie ─────────> SettingsFragment ──> ClockAppearanceFragment, NoteToolsFragment
                                                   └──────────> AppDrawerFragment (ukryte, wybór aplikacji)
```

| Ekran | Plik (linie) | Co robi |
|---|---|---|
| Główny | `ui/HomeFragment.kt` (1369) | notatka, zegar, data, bateria, czas ekranu, do 14 aplikacji (dopasowanie do wysokości: `helper/HomeGrid.kt`), gesty, pasek nad klawiaturą (przyciski: `helper/NoteTools.kt`, cofanie: `helper/NoteHistory.kt`) |
| Lista aplikacji | `ui/AppDrawerFragment.kt` (423), `AppDrawerAdapter.kt` (442) | wyszukiwanie, uruchamianie, zmiana nazwy, ukrywanie, odinstalowanie, wybór aplikacji do miejsca lub gestu |
| Ustawienia | `ui/SettingsFragment.kt` (878) | wszystkie opcje, kopia i przywracanie, folder synchronizacji |
| Wygląd zegara | `ui/ClockAppearanceFragment.kt` (179) | font, rozmiar, odstępy i format zegara oraz daty |
| Przyciski paska | `ui/NoteToolsFragment.kt` | włączanie i kolejność przycisków paska nad klawiaturą |

- Lista aplikacji służy też do wybierania. Tryb podaje liczba `FLAG` w argumentach (`data/Constants.kt`): 100 uruchamianie, 101 ukryte, 1–8 i 209–215 miejsca na ekranie głównym, 11–15 gesty, zegar, kalendarz, czas ekranu.
- `MainActivity.backToHomeScreen()` wraca na ekran główny przy każdym wyjściu z aplikacji. Wyjątki: `isPickingDocument` (wybór pliku, folderu) i `isPrivateSpaceToggling`.
- `restartLauncherIfStale()` tworzy ekran od nowa, gdy od ostatniego razu minęły 4 godziny, i czyści przy tym pamięć podręczną.
- `PinItemActivity` przyjmuje przypinane skróty. `FakeHomeActivity`, zwykle wyłączona, wymusza systemowy wybór launchera.

## Stan ekranów

- Dane, które zmieniają się w trakcie, są w `StateFlow`; ekran zbiera je przez `collectWhileStarted` (`helper/FlowExtensions.kt`), tylko gdy jest widoczny. LiveData nie ma.
- Ustawienia ekrany czytają z `Prefs` przy każdym otwarciu, więc nie potrzebują sygnałów odświeżania.
- Jednorazowe polecenia (okno, wybór launchera) to `ScreenEvent` wysyłane do `MainActivity` przez `MainViewModel.send()`.
- StateFlow pomija wartość równą poprzedniej. `AppListState` celowo nie jest `data class`, bo lista musi się odświeżyć także przy tych samych aplikacjach.

## Dane

| Plik preferencji | Zawartość | Kopia w chmurze |
|---|---|---|
| `app.scratchpad.launcher` | ustawienia, aplikacje na ekranie, ukryte, nazwy nadane przez użytkownika | tak |
| `app.scratchpad.launcher.scratchpad` | notatka, folder i stan synchronizacji | wykluczona (`xml/backup_rules.xml`, `data_extraction_rules.xml`) |

- Dostęp tylko przez `data/Prefs.kt`: każde pole czyta i zapisuje preferencje wprost, bez powiadamiania o zmianach. Nazw plików nie zmieniać (dane i wyjątek z kopii w chmurze).
- Miejsce aplikacji to numer 1–15 (ekran pokazuje 1–14); klucze `APP_NAME_n`, `APP_PACKAGE_n`, `APP_USER_n` i podobne. Nazwa nadana aplikacji ma za klucz sam identyfikator pakietu.
- **Notatka:** jedna, jej jedynym właścicielem jest `NoteViewModel`; ekrany nie czytają jej z `Prefs`. Zapis 300 ms po ostatnim znaku oraz przy wyjściu z ekranu.
- **Synchronizacja** (`helper/ScratchpadSync.kt`, `NoteSync.kt`): jeden `scratchpad.md` w folderze wybranym przez użytkownika, scalanie trójstronne. Folder nie zgłasza zmian, więc ekran główny sprawdza go co 3 s. Pliki obsługuje wątek w tle, synchronizacje idą po jednej (także zmiana folderu czeka), a tekst wpisany w trakcie jest scalany z wynikiem.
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

Gesty obsługują trzy osobne miejsca z progiem 100 pikseli: `listener/OnSwipeTouchListener.kt` (tło), `listener/ViewSwipeTouchListener.kt` (elementy) i detektor notatki w `HomeFragment.initScratchpad()`. Notatka oddaje gest tylko wtedy, gdy nie jest edytowana i nie może się dalej przewinąć.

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
- **Dodane:** notatka z Markdownem, strony (usunięte w forku), synchronizacja, kopia do pliku, widżet (usunięty w forku), ostatnio używane aplikacje, ikony, wygląd zegara, układ 1–3 kolumn (w forku 1–2), kategorie emoji (usunięte w forku).
- „Przycisk ekranu głównego pokazuje ostatnie aplikacje” był wyłączony już w Olauncherze; zakomentowany kod usunięty w forku.

## Testy

Testy jednostkowe obejmują czystą logikę: Markdown, scalanie notatki, kopię, miejsca aplikacji, czas ekranu, ostatnie aplikacje, stan listy aplikacji. `NoteViewModelTest` sprawdza zapis i synchronizację notatki na prawdziwych plikach (Robolectric). Ekrany i gesty nie mają testów; sprawdza je tylko telefon (`scripts/smoke.sh`).

## Słabe miejsca zauważone przy analizie

Z czytania kodu; cztery inne (stara lista ukrytych aplikacji, martwy kod, przytrzymanie, synchronizacja w głównym wątku) poprawione 2026-12-28:

1. **Błąd synchronizacji jest niewidoczny.** `ScratchpadSync.sync()` połyka każdy wyjątek; po utracie dostępu do folderu notatka przestaje się synchronizować bez komunikatu.
2. **„Na koniec” przewija listę.** Po przeniesieniu pierwszej aplikacji na koniec lista przeskakuje za nią na dół (także przed 2026-12-28).

## Trudne miejsca dla Compose

Compose to nowszy sposób budowania ekranów Androida; dziś aplikacja go nie używa.

| Miejsce | Trudność | Dlaczego |
|---|---|---|
| Edytor notatki (`MarkdownEditText`, `MarkdownStyler`) | duża | ukrywanie znaczników, pola wyboru i linki rysują klasy `Span`, których pola tekstowe Compose nie przyjmują; realnie zostaje jako `AndroidView` |
| Gesty notatki i klawiatura | duża | przewijanie, edycja, szczypanie i animacja klawiatury zależą od siebie i od kolejności zdarzeń |
| Lista aplikacji | średnia | filtr, automatyczne uruchamianie i edycja nazwy siedzą w adapterze; logikę trzeba najpierw wydzielić |
| Zegar dopasowany do szerokości | średnia | własny pomiar na `TextClock` |
| `Prefs` bez powiadomień | średnia | Compose odświeża się po zmianie stanu, więc potrzebna warstwa ze `StateFlow` |
| Ustawienia i wygląd zegara | mała | proste wiersze i suwaki; dobry pierwszy kandydat, zgodny z planem Etapu 3 |

## Pomiary wyjściowe

2026-12-28, kod `3651c2f`, wersja release z R8, telefon A059 (Android 17), świeża instalacja z pustą notatką, bez synchronizacji.

| Co | Wynik |
|---|---|
| Rozmiar APK | 2 891 291 B bez podpisu (2,76 MB); 2 972 402 B z podpisem testowym |
| Zimny start | mediana 171 i 176 ms (dwie serie po 10 prób, 165–198 ms) |
| Pamięć (PSS) po 8 s | mediana 146 tys. kB (3 próby, 145–147); pierwsza seria pokazała 188, patrz niżej |

Kod sprzed funkcji (`38fae1e`) zmierzony tego samego dnia: 2 880 870 B, 171 ms, 146 tys. kB, więc funkcje nic nie kosztowały.

Jak powtórzyć, żeby wyniki dało się porównać:

- Release ma inny identyfikator niż debug, więc instaluje się obok i nie trzeba odinstalowywać wersji debug.
- Podpis: `zipalign -P 16 4`, potem `apksigner -JDjava.io.tmpdir=$TMPDIR sign --ks debug.keystore …`.
- Instalacja z `--no-incremental`; stan kompilacji na telefonie `verify`.
- Pierwsze uruchomienie pokazuje systemowe okno wyboru launchera: zamknąć przyciskiem Wstecz i nie liczyć.
- Start: 10 razy `am force-stop`, 2 s przerwy, `am start -W`, wartość `TotalTime`. Pamięć: `dumpsys meminfo`, `TOTAL PSS`.
- Porównanie zawsze tego samego dnia i na przemian (A, B, A): stan telefonu potrafi zmienić pamięć o prawie 30%, czyli więcej niż próg.

## Pomiar próby Compose

2026-12-28, `main` (`5a29c8a`) i `compose-spike` (`173cd68`), release z R8, ten sam telefon i dzień, instalacje na przemian. W Compose jest tylko ekran ustawień.

| Co (mediany) | `main` | Compose | Różnica | Próg |
|---|---|---|---|---|
| APK bez podpisu | 2 891 223 B | 3 623 385 B | +0,70 MB | +2 MB |
| Zimny start (20 i 30 prób) | 173,5 ms | 177,5 ms | +2% | +15% |
| PSS ekranu głównego po 8 s (6 i 3 próby) | 180,4 tys. kB | 182,2 tys. kB | +1% | +15% |
| PSS ekranu głównego, drugi odczyt (po 3 próby) | 40,8 tys. kB | 42,8 tys. kB | +5% | +15% |
| PSS po otwarciu ustawień, drugi odczyt (6 i 3 próby) | 74,1 tys. kB | 63,6 tys. kB | patrz niżej | – |
| Pierwsze otwarcie ustawień, pierwsza / ostatnia klatka (po 10 prób) | 97 / 140 ms | 120 / 123 ms | +23 / −17 ms | – |
| Kolejne otwarcie, pierwsza / ostatnia klatka (po 10 prób) | 69 / 117 ms | 82 / 85 ms | +13 / −32 ms | – |

- Mediany startu w seriach: `main` 173 i 173,5 ms; Compose 187, 172 i 175,5 ms. Rozrzut między seriami jest większy niż różnica wersji.
- Pierwszy `dumpsys meminfo` po starcie pokazuje dodatkowe ok. 100 tys. kB pamięci systemu; dopiero drugi odczyt pokazuje samą aplikację. Do porównań lepszy jest drugi.
- Niższa pamięć ustawień w Compose to głównie bufor grafiki (ok. 10 tys. kB), który system raz przydziela, a raz nie. Bez grafiki obie wersje mają po ok. 31 tys. kB.
- Otwarcie: czas od rozpoznania przytrzymania notatki (dotknięcie + 400 ms) do `FrameCompleted` z `dumpsys gfxinfo … framestats`; chwila dotknięcia z `atrace view input` (`eventTimeNano`), ten sam zegar.
- Nie zmierzono płynności przewijania ani kosztu Compose na ekranie głównym (start i pamięć dotyczą tam nadal widoków). Stan kompilacji `verify`, więc bez przyspieszenia, które Android dodaje po dłuższym używaniu.

## Pomiar po przejściu na StateFlow

2026-12-28, release z R8, ten sam telefon, instalacje na przemian: `3de5b89` (przed), `cb5302a` (po), `3de5b89`.

| Co | Przed | Po | Przed (powtórka) |
|---|---|---|---|
| Zimny start, mediana z 10 | 203,5 ms | 173,5 ms | 175 ms |
| Pamięć (PSS), 3 próby | 46, 51, 40 tys. kB | 43, 49, 40 tys. kB | 43, 51, 40 tys. kB |
| APK bez podpisu | 2 891 243 B | 2 911 858 B | |

Różnic poza rozrzutem nie ma; pierwsza seria była wolniejsza zaraz po instalacji. Pamięć jest dużo niższa niż w pomiarze wyjściowym (146 tys. kB) w obu wersjach; przyczyny nie sprawdzono, porównywać tylko w obrębie tej tabeli.
