#!/bin/sh
# Gradle w sandboksie: pamięć podręczna w projekcie (.narzedzia/gradle, poza gitem; ~/.gradle jest niewidoczny),
# proxy sandboksa przekazane Javie, bo Java nie czyta HTTPS_PROXY. Bez demona: każda komenda ma własną sieć.
# Java nie czyta też TMPDIR, a /tmp jest tu tylko do odczytu; kompilator Kotlina bez osobnego demona z tego samego powodu.
# Użycie jak ./gradlew, np. sh narzedzia/gradle.sh assembleDebug
set -e
opts="-Djava.io.tmpdir=${TMPDIR:-/tmp}"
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
fi
export GRADLE_OPTS="${GRADLE_OPTS:-} $opts"
# $opts bez cudzysłowów celowo: każda opcja to osobny argument.
exec ./gradlew -g .narzedzia/gradle --no-daemon -Pkotlin.compiler.execution.strategy=in-process $opts "$@"
