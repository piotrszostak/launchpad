#!/bin/sh
# Pełne sprawdzenie projektu (uruchamia je bramka przed commitem): ktlint, budowanie, testy, lint Androida.
# Bez demona Gradle: w sandboksie każda komenda ma własną sieć, więc demon z poprzedniej komendy jest nieosiągalny.
set -e
sh narzedzia/ktlint.sh
./gradlew --no-daemon assembleDebug testDebugUnitTest lintDebug
