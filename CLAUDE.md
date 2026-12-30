# launcher

@HANDOVER.md

## Ten projekt

Prywatny launcher na Androida (Kotlin, widoki XML, Gradle): twardy fork Scratchpad Launchera (GPL-3.0), który jest forkiem Olaunchera (tanujnotes/Olauncher). Bez synchronizacji z oryginałami i bez PR-ów do nich.

### Komendy
- W sesji agenta Gradle zawsze przez `sh narzedzia/gradle.sh <zadania>` (zamiast `./gradlew`: pamięć podręczna w projekcie, proxy sandboksa). Poza sesją `./gradlew` działa jak dawniej.
- Zbuduj: `sh narzedzia/gradle.sh assembleDebug`
- Testy jednego pliku: `sh narzedzia/gradle.sh testDebugUnitTest --tests 'app.olauncher.<pakiet>.<Klasa>'`
- Brakujące pakiety SDK: `sh narzedzia/android-sdk.sh` (do `.narzedzia/android-sdk`, z kontrolą sum).
- Sprawdź wszystko (to samo robi bramka): `sh narzedzia/sprawdz.sh` – ktlint, budowanie, testy jednostkowe, lint Androida.
- Formatowanie (przed commitem): `sh narzedzia/ktlint.sh --format`
- Zainstaluj na telefonie jako aktualizację: `adb -s <serial> install -r app/build/outputs/apk/debug/app-debug.apk`
- Uruchom: `adb -s <serial> shell am start -n app.launchpad.launcher.debug/app.olauncher.MainActivity`

### Mapa
- `app/src/main/java/app/olauncher/` – kod: `data/` (preferencje, modele), `helper/`, `listener/` (gesty), `ui/` (ekrany).
- `app/src/main/res/` – układy, teksty (`values-pl` i inne języki), ikony.
- `app/src/test/` – testy jednostkowe.
- `ARCHITECTURE.md` – ekrany, dane, gesty, słabe miejsca, pomiary wyjściowe.
- `IDEAS.md` – funkcje do zrobienia z wywiadu: ważność, kolejność, ustalenia.
- `narzedzia/` – sprawdzenie projektu i ktlint; `scripts/` – backup, przywracanie, smoke (Etap 0).
- `docs/plan.md` – etapy i stan kroków; `docs/decyzje.md` – dziennik decyzji; `docs/zrodla-grafik.md` – źródła grafik.

### Zasady
- Komunikacja po polsku, krótko.
- Pracuj etapami. Przed każdym etapem pokaż plan i czekaj na moją akceptację.
- Każdy krok to jeden commit z jasnym opisem. Po każdym kroku aplikacja musi się budować (`./gradlew assembleDebug`) i przejść testy na telefonie według poziomów opisanych w sekcji „Poziomy testów”.
- Nie dodawaj bibliotek ani uprawnień bez pytania. Dotyczy to też bibliotek testowych i benchmarkowych. Pytając, podaj licencję biblioteki i to, czy jest zgodna z GPL-3.0. Biblioteki zamkniętej albo niezgodnej z GPL nie proponuj. Akceptacja planu etapu obejmuje tylko biblioteki wprost w nim wymienione.
- Przy decyzjach architektonicznych przedstaw 2–3 opcje z plusami i minusami. Wybór należy do mnie.
- Nie commituj keystore'ów, haseł, backupów danych ani zrzutów ekranu z telefonu. Lokalny klucz release trzymam poza repo, a jego ścieżka i hasła są w `~/.gradle/gradle.properties`. Jeśli ich tam nie ma, podpisuj kluczem debug.
- Jeśli podłączonych jest kilka urządzeń, używaj zawsze `adb -s <serial>`. Serial ustal na początku sesji.

### Licencja i przyszłe udostępnienie (GPL-3.0)
Projekt jest na razie prywatny, ale prowadź go tak, żeby dało się go w każdej chwili legalnie udostępnić:
- Nie usuwaj LICENSE, nagłówków licencyjnych ani informacji o autorach. Projekt zostaje na GPL-3.0.
- README: sekcja z podziękowaniami i linkami do Olaunchera i Scratchpad Launchera, informacja, że to zmodyfikowany fork (od którego commita Scratchpada i z jaką datą), oraz informacja o licencji.
- W plikach, które mają nagłówek z prawami autorskimi i które zmieniasz, dopisz krótką adnotację o modyfikacji (rok, ja jako autor zmian). Nie kasuj istniejących nagłówków.
- Jeśli oryginał ma w aplikacji ekran z informacją o licencji albo autorach, zachowaj go. Dodaj tam informację o forku.
- Nazwa i ikona forka nie mogą sugerować, że to oficjalny Olauncher ani Scratchpad.
- Każda wersja, którą mógłbym komuś dać (release), ma tag w git (`launchpad-vX.Y.Z`; same `vX.Y.Z` są zajęte przez historię Scratchpada), żeby źródła dokładnie odpowiadały APK. versionCode zwiększaj przy każdym releasie.
- Nie wprowadzaj zależności ani zasobów (fontów, ikon), których licencja nie pozwala na dystrybucję w projekcie GPL-3.0.

### Testowanie na telefonie przez adb
Testujesz sam, na moim telefonie podłączonym przez adb.
- Na start sprawdź `adb devices`. Jeśli urządzenia nie ma albo jest „unauthorized”, zatrzymaj się i daj mi znać.
- Wszystko, co robisz, dotyczy tylko forka. Nie ruszaj danych oryginalnego launchera ani innych aplikacji. Nie instaluj ani nie odinstalowuj niczego innego.
- W trakcie testów możesz dowolnie czyścić dane forka (`pm clear <applicationId>`), ale dopiero po zrobieniu poprawnego backupu (niżej).
- Do backupu, przywracania i smoke testów używaj skryptów z `scripts/` (powstają w Etapie 0), a nie komend wpisywanych za każdym razem od nowa. Jeśli skrypt wymaga zmiany, popraw go w osobnym commicie.

#### Poziomy testów
- **Smoke (po każdym commicie):** `scripts/smoke.sh`, czyli build, `installDebug` jako aktualizacja (bez odinstalowania), uruchomienie, `KEYCODE_HOME`, `uiautomator dump`, sprawdzenie, że ekran główny i notatka są widoczne, oraz logcat bez AndroidRuntime/FATAL/ANR.
- **Pełny (po każdym ekranie lub funkcji i na koniec etapu):** backup → `adb uninstall` → czysta instalacja → testy scenariuszy → przywrócenie. Zakres: gesty, powrót do ekranu głównego, obrót, tryb ciemny, większa czcionka, zabicie procesu w tle i powrót, profil służbowy.
- **Release (na koniec Etapu 3 i przed każdym tagiem):** według sekcji „Build release (R8)”.

#### Zapis stanu systemu (przed pierwszą zmianą w sesji)
Zapisz do pliku obok backupu:
- Domyślny launcher: `cmd role get-role-holders android.app.role.HOME`. Jeśli ta komenda nie działa: `cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME`.
- Usługi dostępności: `settings get secure enabled_accessibility_services` i `settings get secure accessibility_enabled`.
- Ustawienia, które będziesz zmieniać: `accelerometer_rotation`, `user_rotation`, `font_scale`, tryb nocny (`cmd uimode night`).

Po testach przywróć dokładnie zapisane wartości. Usługi dostępności przywracaj całym zapisanym ciągiem, bez dopisywania ani usuwania wpisów innych aplikacji.

#### Backup mojej konfiguracji (przed pierwszym czyszczeniem w sesji)
1. Skopiuj cały katalog danych forka (shared_prefs, databases, files, datastore):
   `adb exec-out run-as <applicationId> tar -cf - . > .kopie/<data-godzina>/main.tar` (folder w projekcie poza gitem; sesja nie zapisuje w `~/`, decyzja 2026-12-25)
2. Profil służbowy: sprawdź `pm list users`. Jeśli fork działa w profilu służbowym, zrób to samo z `run-as --user <id>`. Jeśli na tym telefonie `run-as --user` nie działa, zgłoś to i nie czyść danych forka w profilu służbowym.
3. Backupy trzymaj poza repo. Nie usuwaj starych.
4. Sprawdź, że backup nie jest pusty i da się go wylistować (`tar -tf`). Bez poprawnego backupu niczego nie czyść.

#### Przywrócenie po testach (obowiązkowe)
1. Jeśli fork jest domyślnym launcherem, najpierw tymczasowo ustaw jako domyślny inny **doinstalowany** launcher, np. oryginalny Scratchpad, nigdy systemowy (`com.nothing.launcher`, pułapka o gestach niżej):
   `cmd role add-role-holder android.app.role.HOME <inny_pakiet>`
   Inaczej system wznowi fork po `force-stop` i fork nadpisze dane w trakcie przywracania.
2. Zainstaluj aktualną wersję debug i zatrzymaj ją (`am force-stop`).
3. Wgraj backup:
   `adb exec-in run-as <applicationId> tar -xf - < main.tar` (i analogicznie dla profilu służbowego).
4. Przywróć zapisany stan systemu (domyślny launcher, usługi dostępności, rotacja, czcionka, tryb nocny).
5. Uruchom aplikację i sprawdź przez adb (uiautomator dump / zrzut), że notatka, ustawienia, ukryte i przypięte aplikacje są jak przed testem.
6. Jeśli w tym kroku zmienił się format danych, przywrócenie starego backupu jest jednocześnie testem migracji. Jeśli dane się nie wczytają, zainstaluj poprzednią wersję (z poprzedniego commita), przywróć do niej backup i zgłoś problem.
7. Jeśli przywrócenie się nie uda, zatrzymaj się, nie kombinuj na ślepo i podaj mi ścieżkę do backupu.

#### Build release (R8)
Release ma inny identyfikator niż debug, więc instaluje się obok, z własnymi pustymi danymi. Debug zostaje na telefonie. Kolejność: backup z wersji debug → zainstaluj release → test → odinstaluj release. run-as działa tylko w buildach debug.

#### Sposób testowania
- Używaj m.in.: `am start` / `input keyevent KEYCODE_HOME`, `input tap|swipe|text`, `uiautomator dump`, `exec-out screencap -p` (zrzuty tylko lokalnie, folder w .gitignore), `logcat` (wyczyść przed testem, potem szukaj AndroidRuntime, FATAL, ANR).
- Obrót: najpierw `settings put system accelerometer_rotation 0`, potem `user_rotation`. Tryb ciemny: `cmd uimode night yes/no`. Czcionka: `font_scale`.
- Na czas testu możesz ustawić fork jako domyślny launcher (`cmd role add-role-holder android.app.role.HOME <applicationId>`).
- Po teście daj krótki raport: poziom testu, co sprawdziłeś (OK/błąd), istotne fragmenty logcata, czy konfiguracja i stan systemu zostały przywrócone, oraz listę rzeczy do ręcznego sprawdzenia.

### Ustalenia o tym repo
- Debug ma końcówkę `.debug` w identyfikatorze (`applicationIdSuffix`). `run-as`, `pm clear`, backup i smoke dotyczą więc `<applicationId>.debug`, a release `<applicationId>`.
- Nazwy plików preferencji w `Prefs.kt` (`app.scratchpad.launcher…`) nie zależą od identyfikatora. Nie zmieniaj ich: zgubiłoby to dane i wyjątek, który trzyma notatkę poza kopią w chmurze.
- Punkt wyjścia: Scratchpad 2026.12.3, commit `8e50298`, 2026-12-23.
- Remote'y `scratchpad` i `olauncher` tylko do podglądu, push zablokowany (`no_push`). Na serwer wysyła wyłącznie właściciel.
- Commity bez podpisu Claude. Po przejściu testów commituj bez pytania.
- Build wymaga JDK 21 i Android SDK (`local.properties`, poza gitem).

### Pułapki
- Launchera Nothing (`com.nothing.launcher`) nigdy nie ustawiaj jako domyślnego, nawet na chwilę: jego ekran powitalny blokuje gesty „ekran główny” i „ostatnie” (zostaje samo „wstecz”) i zeruje `user_setup_complete`. Skrypty z `scripts/` sprawdzają nawigację (`scripts/nawigacja.sh`); po teście bez nich sprawdź ją sam. Naprawa: `settings put secure user_setup_complete 1` i `am force-stop com.nothing.introduction`.
- Pakiety kodu to nadal `app.olauncher`, więc ekran uruchamiasz przez `am start -n app.launchpad.launcher.debug/app.olauncher.MainActivity`.
- Od 2026-12-29 domyślnym launcherem właściciela jest launchpad debug, używany na co dzień, z prawdziwą notatką: przed każdym testem, który pisze w notatce albo zmienia ustawienia, zrób `scripts/backup.sh`, a po nim przywróć dane. Oryginalny Scratchpad nadal jest zainstalowany i wygląda prawie tak samo; przed dotknięciami sprawdzaj `dumpsys activity activities | grep topResumedActivity`.
- `sdkmanager` z nowych narzędzi Google'a wieszał się i domyślnie wysyła statystyki. Pakiety SDK pobieraj jako zip z `dl.google.com/android/repository` i sprawdzaj sumę z `repository2-3.xml`.
- `installDebug` szuka `adb` w SDK. `~/Android/Sdk/platform-tools/adb` to dowiązanie do `/usr/bin/adb`; bez niego instalacja pada z „Cannot run program”.
- Gradle działa w sandboksie z własną siecią i nie połączy się z serwerem adb, więc `installDebug` z sesji agenta nie zadziała. Instaluj przez `adb install -r` (adb działa poza sandboksem); tak samo w `scripts/smoke.sh`.
- Poza sandboksem działa tylko proste `adb …`: z przekierowaniem (`>`), `$(…)` albo wewnątrz skryptu adb trafia do sandboksa, startuje własny serwer i pisze „device not found”. Wyjście zapisuj narzędziem Write. Skrypty z `scripts/` mają wyjątek i widzą telefon, ale tylko wywołane dokładnie jako `sh scripts/<nazwa>.sh <serial> …`.
- Dłuższy scenariusz na telefonie (dotknięcia, pętle, `$(…)`) zapisz do pliku, wgraj `adb push` do `/data/local/tmp/` i uruchom `adb -s <serial> shell sh /data/local/tmp/<plik>`; zrzut zrób tam przez `screencap -p` i pobierz `adb pull`. Po teście usuń te pliki z telefonu.
- Telefon gaśnie po 60 s i blokuje się PIN-em, a `am start` z zablokowanego nie pokaże ekranu. Przygotuj APK i skrypty wcześniej, a tuż przed testem sprawdź `dumpsys window | grep isKeyguardShowing`; przy `true` poproś właściciela o odblokowanie.
- Z telefonu może w tym samym czasie korzystać inna sesja (np. test innej aplikacji). Przed testem i przed każdą serią dotknięć sprawdź `topResumedActivity`: obca aplikacja, której nie otwierałeś, znaczy, że telefon jest zajęty; wtedy przerwij i powiedz właścicielowi.
- Przytrzymanie w teście (ustawienia) musi trwać co najmniej 1,5 s (`input swipe x y x y 1500`): launcher reaguje dopiero po ok. 0,9 s. Przed każdym `uiautomator dump` usuń stary plik, bo nieudany odczyt zostawia poprzedni ekran.
- Cofanie w notatce ma własną historię (`helper/NoteHistory.kt`). Systemowa historia pola tekstowego skleja całe pisanie w jeden krok i jedno „Cofnij” potrafi opróżnić notatkę; nie wracaj do niej.
- Sandbox nie widzi `~/Android/Sdk`, `~/.gradle` ani `~/.android` (ustawienia projektu nie otwierają katalogu domowego). SDK jest w `.narzedzia/android-sdk` (`local.properties` tam wskazuje), pamięć Gradle w `.narzedzia/gradle`. Folderu `.narzedzia/` nie kasuj bez potrzeby: pobieranie od nowa trwa kilka minut.
- Debug podpisuje stały klucz `debug.keystore` w katalogu projektu (poza gitem, hasło standardowe `android`). Nie usuwaj go: APK z innym kluczem nie zainstaluje się jako aktualizacja, a odinstalowanie kasuje dane. Podpis release bierze `RELEASE_KEYSTORE_PATH`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS` i `RELEASE_KEY_PASSWORD` z `~/.gradle/gradle.properties`; sesja ich nie widzi, więc wydanie buduje właściciel, a sesja dostaje APK bez podpisu.
- Ostrzeżenie Gradle „Unable to tunnel through proxy… 407” przy liście pakietów SDK jest nieszkodliwe (Gradle sprawdza aktualizacje SDK bez logowania do proxy).
- Notatkę czytaj i zmieniaj tylko przez `NoteViewModel`, nigdy przez `Prefs.scratchpadText`: ViewModel trzyma ją w pamięci i nadpisałby zmianę zrobioną obok.
- StateFlow nie powiadamia o wartości równej poprzedniej. Gdy ekran ma się odświeżyć także wtedy, klasa stanu nie może być `data class` (przykład: `AppListState`).
- W trakcie pracy dodawaj `--offline` do `narzedzia/gradle.sh`: bez tego Gradle czeka na listę pakietów SDK z sieci.
- Stare uwagi ktlinta w `app/ktlint-baseline.xml` są zapisane po numerach linii. Linie dodane w środku `Prefs.kt` potrafią je „obudzić”; nowe ustawienia dopisuj na końcu klasy `Prefs` zamiast odświeżać stan wyjściowy. Gdy trzeba usunąć linie ze środka: wygeneruj stan wyjściowy od nowa do osobnego pliku (`ktlint --baseline=<nowy plik>`), porównaj liczbę uwag na plik i regułę ze starym i podmień tylko, gdy żadna nie przybyła.
- Nowy napis musi mieć tłumaczenie we wszystkich `values-*`, inaczej lint zatrzyma commit („is not translated in…”).
- Część ekranów ma też układ w `layout-land`. Klasę widoku zmieniaj w obu plikach: przy różnych klasach powiązanie układu daje zwykłe `View` i kompilacja pada z „Unresolved reference”.
- Test uruchamiający `MainActivity` musi mieć regułę `FreshViewModels`: androidx trzyma obiekt aplikacji z pierwszego testu i bez niej ekran pracuje na cudzych danych, a wynik zależy od kolejności testów.
- Smoke z „nie widać mainLayout”: najpierw sprawdź `package` w `.kopie/smoke/start.xml`. Przychodzące połączenie zasłania launcher; wtedy nie ruszaj telefonu do końca rozmowy.
- Pamięć porównuj z drugiego odczytu `dumpsys meminfo` (4 s po pierwszym): pierwszy po starcie dolicza ok. 100 tys. kB pamięci systemu.
- Emulator (czysty Android 17) nie ruszy w sandboksie, bo nie widać tam `/dev/kvm`: właściciel uruchamia w terminalu `sh .narzedzia/emulatory.sh u01` (serial `emulator-5554`, u02 `5556`, u03 `5558`), Ty sterujesz przez `adb -s`. Język: `settings put system system_locales pl-PL`, klawiatura: `settings put secure show_ime_with_hard_keyboard 1`, potem `reboot`. Każdy start czyści dane; wyłączasz przez `adb -s <serial> emu kill`.
- Komputer właściciela bywa podłączony do internetu przez telefon (tethering USB, tym samym kablem co adb): restart telefonu odcina też sesję, a po nim tethering trzeba włączyć ręcznie. Przed restartem uprzedź właściciela, a sprawdzenie po starcie zostaw jako skrypt w `/data/local/tmp/`, który czeka na odblokowanie i zapisuje wynik do pliku.
- Okno z polem tekstowym ustawiaj u góry ekranu (wzór: `ui/NumberDialog.kt`): wyśrodkowane chowa przyciski pod klawiaturą, a `ADJUST_RESIZE` tego nie naprawia.
- `recreate()` wraca na ekran główny (`onStop` → `backToHomeScreen`). Gdy ekran ma zostać, ustaw flagę w `MainViewModel` (wzór: `isResizingText`). Odtwarzany ekran działa już w `onCreate`, zanim okno jest gotowe: pasek stanu tylko przez `window.decorView.windowInsetsController`.
- Po `adb install -r` odczekaj ok. 5 s przed `am start`: start w trakcie podmiany daje w logu awarię z kodu Androida, nie naszego. Dwie instalacje w ciągu ok. minuty wywołują okno „keeps stopping”, które zasłania ekran i psuje smoke: odczekaj ponad minutę i powtórz. Awarie pokazuje `dumpsys dropbox --print data_app_crash`; ta ma w śladzie `GraphicsEnvironment`.
- Dwie sesje zmieniające kod w tym folderze blokują sobie commity: bramka chce wszystkich zmian w `app/` w jednym commicie. Druga sesja zaczyna zmiany dopiero po commicie pierwszej.
- Widok na cały ekran, który przyjmuje fokus (`focusableInTouchMode`), musi mieć `defaultFocusHighlightEnabled="false"`: inaczej Android kładzie na niego białą poświatę, także przy obsłudze dotykiem. W teście podświetlenie widać dopiero w drugim rysowaniu, po sekundzie (wzór: `HomeFocusHighlightTest`).
- `grep` na telefonie nie zna `\|` i bez błędu nic nie znajduje: w skryptach dla `adb shell` pisz `grep -E 'a|b'`.
- Liczba w ustawieniach to wiersz `ui/StepperRow.kt` z zakresem w `helper/Steps.kt`, bez list; suwak (`ui/SliderRow.kt`) tylko w wyglądzie zegara, gdzie podgląd pokazuje zmianę. Jednostka to procent, a gdzie się nie da, `dp`; nigdy sama liczba (poza liczbą sztuk) ani `sp`. Test przebudowy ekranu ustawień wymaga `controller.windowFocusChanged(true)`: przebudowa czeka na fokus okna.
- „Panel podglądu” w zasadach niżej oznacza tu telefon przez adb (zrzut `screencap` i `uiautomator dump`).

# Jak ze mną pracować

Ogólne zasady są w osobistym `~/.claude/CLAUDE.md`; tu tylko dodatki projektu i rozstrzygnięcia.

- W planie przed zmianą jest też punkt „Podagenci: które kroki równolegle”.
- Moje „ok” na plan to wyraźna prośba o podagentów z punktu „Podagenci”. Po „ok” kroki idą jeden po drugim bez stawania. Przerwa tylko na kartę decyzji, sprawdzenie na telefonie albo błąd.
- Pod koniec kroku usuwasz własne pliki robocze (szkice, makiety po wyborze, stare kopie i wersje) i wymieniasz je w raporcie.
- `HANDOVER.md` jest w `.gitignore`: nie dodajesz go do commita.
- Moje zasady i skille (wygrywa z zasadą ogólną o `~/.claude/`): trafiają do tego projektu (`CLAUDE.md`, `.claude/skills/`), nigdy do `~/.claude/`. Przydatne też innym albo przyszłym projektom zapisujesz jako propozycję do centrali; przy zasadzie nagłówek może mieć `sekcja:` (nagłówek z `CLAUDE.md`), przy skillu `skill:` (jego nazwa). Cel „ogólne” to każda praca z Claude'em, „wzór” – projekty z centrali.
- Zaproponuj w porę także: `/szybki-start` po przerwie, gdy chcę tylko puścić pracę; kopię w prywatnym repozytorium (ja wysyłam), gdy od ostatniej kopii przybyło kilka commitów; testy głównych ścieżek na telefonie (testy instrumentalne), gdy któraś ścieżka zepsuła się drugi raz.

# Praca z kodem

- Dopóki „Ten projekt” wyżej nie jest uzupełniony: zaproponuj `/nowy-projekt`.
- Commit to samo `git commit -m "…"` (kilka `-m` na akapity), bez `cd`, `&&`, potoków i heredoca: w projekcie z kontenerem tylko taka komenda działa poza sandboxem, gdzie bramka może uruchomić kontener. Do commita dodajesz konkretne pliki (`git add <pliki>`), nigdy `git add -A` ani `git add .`: w sandboxie `git status` pokazuje puste pliki-zaślepki (`.bashrc`, `.gitconfig`, `.mcp.json`…), które nie są częścią projektu.
- Przed commitem uruchamiasz formatowanie projektu (komenda w „Ten projekt”; z kontenerem `./zbuduj formatuj`).
- Żadne elementy nie mogą się stykać (także ramki, linie i podkreślenia): między nimi zawsze odstęp ze zmiennej.

# Granice pracy

- Pracujesz wyłącznie w folderze tego projektu. Nie czytasz ani nie zapisujesz plików poza nim, w szczególności w katalogu domowym (`~/`). Wyjątek tylko do odczytu: skille z `~/.claude/skills/` (z ich plikami) i, dla `/post-mortem`, zapisy rozmów w `~/.claude/projects/`. Reszty `~/.claude/` nie czytasz.
- Gdy zadanie wymaga pliku spoza projektu, zatrzymaj się i poproś mnie o skopiowanie go do projektu albo o `/add-dir`.
- Blokady w `.claude/settings.json` (odczyt i zapis poza projektem, sandbox) to część projektu. Plików ustawień Claude Code (`.claude/settings*.json`, `.claude/hooks/`) nie zmieniasz sam, także gdy narzędzie zapyta mnie o zgodę na zapis. Gdy potrzebny jest wyjątek: karta decyzji z tym, co wyjątek otwiera, a po akceptacji zapisujesz propozycję `.claude/do-projektu/<krótka-nazwa>.md` z nagłówkiem między liniami `---` (samo `dlaczego:` jednym zdaniem) i samym fragmentem JSON pod nim, a mnie mówisz, żebym w edytorze centrali („Do zrobienia”) kliknął „Wgraj do projektu”, i przypominasz o restarcie. Fragment do wklejenia podajesz tylko, gdy edytora nie ma pod ręką (np. sesja w kontenerze bez dostępu do niego).
- `zbuduj`, `narzedzia/` i `.githooks/` (np. `SPRAWDZANE` i `SPRAWDZENIE` bramki) to pliki projektu, nie ustawienia: zmieniasz je sam narzędziami Edit i Write po mojej zgodzie w oknie, także bez kontenera, a nie Bashem ani propozycją do centrali (wyjątek: poziom kontenera, niżej).
- Na poziomie kontenera (`.claude/poziom` to `kontener`, sesja z `./claude-w-kontenerze`) `zbuduj`, `narzedzia/` i `.githooks/` są tylko do odczytu. Ich nowe wersje zapisujesz w `.claude/kontener/do-naniesienia/` pod tą samą ścieżką (np. `.claude/kontener/do-naniesienia/.githooks/pre-commit`), mówisz, co zmieniasz, i prosisz, żebym zamknął sesję i uruchomił `./claude-w-kontenerze` od nowa: pokaże różnicę i zapyta, czy nanieść. Commit robisz po naniesieniu. Narzędzia języka dopisujesz do `.claude/kontener/Containerfile` (obraz przebuduje się przy następnym uruchomieniu); osobnego kontenera narzędzi (`./zbuduj` z podmanem) tu nie ma, bo w kontenerze nie ma podmana.
- Gdy kontener jest dobrany (`./zbuduj` nie jest już zaślepką), narzędzia języka działają tylko w kontenerze, bez sieci. Komendy z siecią (`./zbuduj pobierz`, `odbuduj-narzedzia`, `aktualizuj-narzedzia`) uruchamiasz tylko za moją wiedzą i pokazujesz raport połączeń.
- Odmowa z sandboxa albo blokady to informacja, a nie przeszkoda do obejścia: powiedz, czego brakuje, i zaproponuj najwęższy wyjątek.
- Narzędzia z katalogu domowego (SDK, pamięć menedżera pakietów) nie da się otworzyć z ustawień projektu: Claude Code pomija tam `allowRead`/`allowWrite` pod `~/`. Proponuj narzędzia w folderze projektu (poza gitem, z kontrolą sum) albo instalację systemową; Java nie czyta `HTTPS_PROXY`, więc proxy sandboksa podajesz jej jako `-Dhttps.proxyHost/Port/User/Password` i `-Djdk.http.auth.tunneling.disabledSchemes=`.
