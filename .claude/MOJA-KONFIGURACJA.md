# Mapa konfiguracji projektu launcher

Założony z centrali 2026-12-25 (istniejący kod i zasady projektu, szybka ścieżka). Następny przegląd (`/przeglad-zasad`): 2027-01-25.

| Co | Gdzie leży | Co robi | Jak wyłączyć |
| -- | ---------- | ------- | ------------ |
| Zasady pracy z agentem | `~/.claude/CLAUDE.md` (ogólne, od 2026-12-28 tylko tam) i `CLAUDE.md` (dodatki projektu) | styl rozmowy, karty decyzji, małe kroki z commitem, granice pracy | usuń linię |
| Notatka dla następnej sesji | `HANDOVER.md` (poza gitem), wczytywana przez `@HANDOVER.md` w `CLAUDE.md` | nowa sesja zaczyna tam, gdzie skończyła poprzednia | usuń linię `@HANDOVER.md` |
| Skille ogólne | `~/.claude/skills/` (wspólne dla projektów, kopiuje je `./wgraj-ogolne` centrali) | procedury na `/nazwa` albo same, gdy pasują; spis w centrali (`KATALOG.md`) | w tym projekcie: `"<nazwa>": "off"` w `skillOverrides` w `.claude/settings.json` |
| Skille obsługi centrali | `.claude/skills/` | `/nowy-projekt`, `/aktualizuj-projekt`, `/sprawdz-izolacje` | usuń folder skilla |
| Blokada odczytu i zapisu poza projektem | `.claude/settings.json`, `permissions.block…OutsideWorkingDirectories` | narzędzia plikowe nie wychodzą poza projekt | usuń klucz (osłabia izolację) |
| Sandbox Basha | `.claude/settings.json`, `sandbox` | polecenia powłoki nie widzą `~/` (poza `~/.gitconfig` oraz `~/.claude/skills` i `~/.claude/projects`, otwartymi w `~/.claude/settings.json`) ani dysków w `/mnt`, `/media`, `/run/media`, ani gniazd pulpitu i usług użytkownika (`/run/user`, `/tmp/.X11-unix`), nie dostają zmiennych z tokenami (`sandbox.credentials.envVars`), idą bez pytania o zgodę | `"enabled": false` (osłabia izolację) |
| Dane konta w `~/.claude` | `.claude/settings.json`, `permissions.deny` (`Read(~/.claude/…)`) | narzędzia plikowe nie czytają kopii `.claude.json`, migawek powłoki, historii plików i innych danych sesji (Claude Code sam przepuszcza odczyt `~/.claude`) | usuń wpis (osłabia izolację) |
| Wyjątki spod sandboxa | `.claude/settings.json`, `sandbox.excludedCommands` | domyślnie `git merge`, `git worktree remove`, `git worktree prune`, `git config --remove-section` i `adb` (od 2026-12-01), a w tym projekcie `sh scripts/backup.sh`, `restore.sh` i `smoke.sh` (od 2026-12-26, bo adb ze skryptu w sandboksie nie widzi telefonu); z kontenerem także `./zbuduj …` i `git commit …` (Podman) działają poza sandboxem | usuń wpis |
| Strażnik wyjątku | `.claude/settings.json`, `permissions.ask` i `sandbox.filesystem.denyWrite` | Bash nie zmieni `zbuduj`, `narzedzia/`, `.githooks/` (a `.claude/hooks` i `.claude/skills` chroni sam Claude Code); Edit i Write pytają o zgodę; plików ustawień agent nie zmienia wcale, zmieniasz je sam | usuń wpis |
| Blokada gita | `.claude/hooks/blokada-gita.js` | zatrzymuje `push`, kasowanie zmian i historii, omijanie bramki | usuń wpis `PreToolUse` w ustawieniach |
| Hook adb | `.claude/hooks/adb-poza-sandboksem.js` (tylko poziom izolacji) | zatrzymuje adb z potokiem, przekierowaniem, `$(…)` albo inną komendą w linii, bo trafia wtedy do sandboksa i nie widzi telefonu; w odmowie podaje poprawną postać | usuń jego wpis `PreToolUse` w ustawieniach |
| Bez podpisu Claude | `.claude/settings.json`, `attribution` | commity i PR bez `Co-Authored-By` | usuń klucz |
| Bramka przed commitem | `.githooks/pre-commit`, włączona przez `./zaloz-projekt` | od początku zatrzymuje sekrety; sprawdzanie kodu ustawia `/nowy-projekt` | `git config --unset core.hooksPath` |
| Autor commitów | `.git/config` projektu, `user.name` i `user.email` | kopia z `~/.gitconfig`, bo sandbox go nie widzi; wpisują skrypty centrali | `git config --unset user.name` (commit agenta przestanie działać) |
| Wersja centrali | `.claude/centrala-wersja` | commit centrali, z którego pochodzi wzór; od niego `./aktualizuj-projekt` liczy zmiany wzoru | usuń plik (aktualizacje z centrali przestaną działać) |
| Dziennik decyzji | `docs/decyzje.md` | decyzje o aplikacji z powodem i odrzuconymi opcjami | — |
| Zasady projektu (fork, GPL, testy na telefonie) | `CLAUDE.md`, „Ten projekt” | Twoje zasady sprzed startu, słowo w słowo, plus komendy, mapa i pułapki | usuń linię |
| Wyłączone zasady wzoru | `.claude/zasady-wylaczone.md` | panel podglądu i udawany telefon w przeglądarce – nie dotyczą aplikacji na Androida | edytor centrali albo przenieś linię do `CLAUDE.md` |
| Sieć do budowania | `.claude/settings.json`, `sandbox.network.allowedDomains` | Gradle i skrypty pobierają z Google, Mavena i Gradle | usuń wpisy (pobieranie bibliotek przestanie działać) |
| Ukryte hasła Gradle | `.claude/settings.json`, `sandbox.filesystem.denyRead` (`~/.gradle/gradle.properties`) | agent nie czyta haseł klucza release | usuń wpis (osłabia izolację) |
| Narzędzia Androida w projekcie | `narzedzia/android-sdk.sh`, `narzedzia/gradle.sh`, `local.properties`; pliki w `.narzedzia/` poza gitem | SDK (platforma 35, build-tools 35.0.0) i pamięć Gradle w projekcie; Gradle przez proxy sandboksa | usuń `.narzedzia/` i przywróć `sdk.dir` w `local.properties` (w sesji nie zbudujesz) |
| Stały klucz debug | `debug.keystore` (poza gitem), `signingConfigs.debug` w `app/build.gradle` | każda wersja debug instaluje się jako aktualizacja | — (usunięcie = odinstalowanie aplikacji z danymi) |
| Skille na prośbę | `.claude/settings.json`, `skillOverrides` (wgrane z edytora 2026-12-25) | `/szkic`, `/prototyp`, `/makiety`, `/symulacja-uzytkownikow`, `/szybki-start`, `/przeglad-zasad`, `/ocena-projektu` działają tylko na wywołanie; agent je proponuje („Zaproponuj w porę”) | usuń wpis (skill znów sam się włącza) |
| Sprawdzenie na telefonie | skill `na-telefonie` (`~/.claude/skills/`) | zostaje automatyczne, bo zasady projektu wymagają testów na telefonie | `"na-telefonie": "user-invocable-only"` w `skillOverrides` |
| Formatowanie Kotlina | `narzedzia/ktlint.sh`, `.editorconfig`; plik `.narzedzia/ktlint-cli-1.8.0-all.jar` poza gitem, stare uwagi w `app/ktlint-baseline.xml` | ktlint 1.8.0 w stylu Android Studio, pobierany z kontrolą sumy | usuń z bramki i `narzedzia/sprawdz.sh` |
| Pełne sprawdzenie | `narzedzia/sprawdz.sh`, w bramce `SPRAWDZENIE` | ktlint, budowanie debug, testy jednostkowe, lint Androida (stare uwagi w `app/lint-baseline.xml`) | wyczyść `SPRAWDZENIE` w `.githooks/pre-commit` |

## Zmiany z edytora

- 2026-12-26: uprawnienia: propozycja Claude'a – W sandboksie każda komenda ma własną sieć, więc adb wywołane ze skryptu nie widzi telefonu (startuje własny serwer adb bez urządzeń); wyjątek `adb *` działa tylko dla bezpośredniego `adb …`.

- 2026-12-26: aktualizacja z centrali 6a03f32 → 805c8bf, naniesione proste zmiany: 1

- 2026-12-25: uprawnienia: propozycja Claude'a – Gradle w sandboksie nie widzi Android SDK ani swojej pamięci podręcznej w katalogu domowym i nie dosięga serwerów Google i Mavena, więc aplikacja się nie buduje; skille „na prośbę” mają działać tylko na wywołanie.
