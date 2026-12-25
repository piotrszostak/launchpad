#!/bin/sh
# Gradle w sandboksie: pamięć podręczna w projekcie (.narzedzia/gradle, poza gitem; ~/.gradle jest niewidoczny),
# proxy sandboksa przekazane Javie, bo Java nie czyta HTTPS_PROXY. Bez demona: każda komenda ma własną sieć.
# Użycie jak ./gradlew, np. sh narzedzia/gradle.sh assembleDebug
set -e
opts=""
if [ -n "$HTTPS_PROXY" ]; then
  p=${HTTPS_PROXY#*://}
  auth=${p%@*}
  hp=${p##*@}
  host=${hp%:*}
  port=${hp##*:}
  for s in http https; do
    opts="$opts -D$s.proxyHost=$host -D$s.proxyPort=$port"
    if [ "$auth" != "$p" ]; then
      opts="$opts -D$s.proxyUser=${auth%%:*} -D$s.proxyPassword=${auth#*:}"
    fi
  done
  opts="$opts -Djdk.http.auth.tunneling.disabledSchemes="
  export GRADLE_OPTS="${GRADLE_OPTS:-} $opts"
fi
# $opts bez cudzysłowów celowo: każda opcja to osobny argument.
exec ./gradlew -g .narzedzia/gradle --no-daemon $opts "$@"
