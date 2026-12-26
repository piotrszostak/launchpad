---
rodzaj: ustawienie
cel: projekt
dlaczego: W sandboksie każda komenda ma własną sieć, więc adb wywołane ze skryptu nie widzi telefonu (startuje własny serwer adb bez urządzeń); wyjątek `adb *` działa tylko dla bezpośredniego `adb …`.
---
Dopisać do `sandbox.excludedCommands` w `.claude/settings.json` (obok `"adb *"`):

```json
{"sandbox": {"excludedCommands": ["sh scripts/backup.sh *", "sh scripts/restore.sh *", "sh scripts/smoke.sh *"]}}
```

Co otwiera: te trzy skrypty działają poza sandboksem, z dostępem jak użytkownik. Same nie budują (Gradle zostaje w sandboksie), tylko wołają adb i zapisują kopie w `.kopie/` projektu. Pliki w `scripts/` zmienia się w commitach, więc treść skryptu widać w historii gita.
