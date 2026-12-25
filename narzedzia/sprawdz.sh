#!/bin/sh
# Pełne sprawdzenie projektu (uruchamia je bramka przed commitem): ktlint, budowanie, testy od nowa, lint Androida.
set -e
sh narzedzia/ktlint.sh
sh narzedzia/gradle.sh assembleDebug testDebugUnitTest --rerun lintDebug
