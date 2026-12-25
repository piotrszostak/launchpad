#!/bin/sh
# ktlint dla kodu Kotlina. Bez argumentów sprawdza, z --format poprawia układ.
# Plik narzędzia leży poza gitem (.narzedzia/); brakujący pobiera się z Maven Central z kontrolą sumy.
set -e
WERSJA=1.8.0
SHA256=369ad2b789f95a011f807e1fcb690ccef80bd7cd014fd139e73ae82dcc0baeab
JAR=.narzedzia/ktlint-cli-$WERSJA-all.jar
if [ ! -f "$JAR" ]; then
  mkdir -p .narzedzia
  curl -sSfL -o "$JAR.tmp" "https://repo1.maven.org/maven2/com/pinterest/ktlint/ktlint-cli/$WERSJA/ktlint-cli-$WERSJA-all.jar"
  mv "$JAR.tmp" "$JAR"
fi
if ! echo "$SHA256  $JAR" | sha256sum -c --status; then
  echo "ktlint: suma kontrolna $JAR się nie zgadza. Usuń plik i uruchom ponownie." >&2
  exit 1
fi
exec java -jar "$JAR" --relative --baseline=app/ktlint-baseline.xml "$@" 'app/src/**/*.kt'
