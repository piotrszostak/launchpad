#!/bin/sh
# Android SDK w projekcie (.narzedzia/android-sdk, poza gitem): sandbox nie widzi ~/Android/Sdk.
# Pakiety jako zip z dl.google.com, suma SHA-1 z repository2-3.xml (sdkmanager się wieszał i wysyła statystyki).
# Zmiana compileSdk albo wersji AGP: dopisz pakiet z nowej wersji repository2-3.xml.
set -e
SDK=.narzedzia/android-sdk
URL=https://dl.google.com/android/repository
pakiet() { # <katalog w SDK> <plik zip> <sha1>
  [ -f "$SDK/$1/source.properties" ] && return 0
  tmp=$(mktemp -d)
  curl -sSfL -o "$tmp/p.zip" "$URL/$2"
  if ! echo "$3  $tmp/p.zip" | sha1sum -c --status; then
    echo "android-sdk: suma $2 się nie zgadza." >&2
    rm -rf "$tmp"
    exit 1
  fi
  unzip -q "$tmp/p.zip" -d "$tmp/x"
  mkdir -p "$(dirname "$SDK/$1")"
  rm -rf "$SDK/$1"
  mv "$tmp"/x/* "$SDK/$1"
  rm -rf "$tmp"
  echo "android-sdk: $1 gotowe"
}
pakiet platforms/android-35 platform-35_r02.zip 0bb560a90a7a2cbd0dd8348224d518b638fe7949
pakiet build-tools/35.0.0 build-tools_r35_linux.zip 2cfaa0bbb2336e9ec18ed3ecea84fa2e2af607bc
