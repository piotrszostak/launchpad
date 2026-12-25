---
rodzaj: zasada
cel: wzór
sekcja: Granice pracy
dlaczego: W projekcie launcher wpisy allowRead/allowWrite w ustawieniach projektu dla ~/Android/Sdk i ~/.gradle nie zadziałały (sieć i denyRead tak), więc wyjątku na katalog domowy z ustawień projektu nie warto proponować.
---
- Narzędzia z katalogu domowego (SDK, pamięć menedżera pakietów) nie da się otworzyć z ustawień projektu: Claude Code pomija tam `allowRead`/`allowWrite` pod `~/`. Proponuj narzędzia w folderze projektu (poza gitem, z kontrolą sum) albo instalację systemową; Java nie czyta `HTTPS_PROXY`, więc proxy sandboksa podajesz jej jako `-Dhttps.proxyHost/Port/User/Password` i `-Djdk.http.auth.tunneling.disabledSchemes=`.
