---
rodzaj: ustawienie
cel: projekt
dlaczego: Gradle w sandboksie nie widzi Android SDK ani swojej pamięci podręcznej w katalogu domowym i nie dosięga serwerów Google i Mavena, więc aplikacja się nie buduje; skille „na prośbę” mają działać tylko na wywołanie.
---
{
  "sandbox": {
    "filesystem": {
      "allowRead": ["~/Android/Sdk", "~/.gradle", "~/.android/debug.keystore"],
      "denyRead": ["~/.gradle/gradle.properties"],
      "allowWrite": ["~/.gradle"]
    },
    "network": {
      "allowedDomains": [
        "dl.google.com",
        "maven.google.com",
        "repo.maven.apache.org",
        "repo1.maven.org",
        "services.gradle.org",
        "downloads.gradle.org",
        "plugins.gradle.org",
        "plugins-artifacts.gradle.org"
      ]
    }
  },
  "skillOverrides": {
    "szkic": "user-invocable-only",
    "prototyp": "user-invocable-only",
    "makiety": "user-invocable-only",
    "symulacja-uzytkownikow": "user-invocable-only",
    "szybki-start": "user-invocable-only",
    "przeglad-zasad": "user-invocable-only",
    "ocena-projektu": "user-invocable-only"
  }
}
