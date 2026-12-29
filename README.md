# launchpad

A minimal Android launcher with a note that is always open on your home screen.

Write something down without opening an app. Your most-used apps sit below the note, as names instead of icons.

launchpad is an unofficial, modified fork of [Scratchpad Launcher](https://github.com/mstcgalis/scratchpad-launcher), which is itself a fork of [Olauncher](https://github.com/tanujnotes/Olauncher). It is not affiliated with or endorsed by either project.

## Features

- **Always-open note** with live Markdown, tickable to-dos and tappable links
- **Editing toolbar** above the keyboard, optional, with buttons you pick and reorder
- **Up to 14 apps** on the home screen, in one or two columns, with adjustable height
- **Type to launch**: swipe up, type a few letters, and the app opens when one match is left
- **Gestures** for recent apps, notifications, search and screen lock
- **Folder sync** of the note as `scratchpad.md`, for example with Syncthing or Obsidian
- **One-file backup** of the note, apps and settings
- **Work profile, dual apps and private space** support

## Privacy

No accounts, ads or analytics. The app does not request internet permission; links and web searches open in your browser. The note stays on your device and out of Android's cloud backup, unless you turn on folder sync or export a backup yourself.

The accessibility service is optional and off by default. It is used only to lock the screen with a double tap and to open recent apps with a swipe.

## Build

Requires Android 7.0 or newer to run, and JDK 21 and the Android SDK to build:

```sh
./gradlew assembleDebug
```

The APK is saved to `app/build/outputs/apk/debug/app-debug.apk`. Development notes in this repository are in Polish.

## Credits

- [Olauncher](https://github.com/tanujnotes/Olauncher) by tanujnotes: the launcher everything here is built on
- [Scratchpad Launcher](https://github.com/mstcgalis/scratchpad-launcher) by Daniel Gális: the note on the home screen and the features around it

launchpad is based on Scratchpad Launcher 2026.12.3, commit [`8e50298`](https://github.com/mstcgalis/scratchpad-launcher/commit/8e502984c6bcf032cf05fb8b5e6fe8217b0edac4) of 23 December 2026. It has been modified since 25 December 2026; the changes are in the git history.

## License

[GPL-3.0](LICENSE), the same as both original projects.

The clock and note fonts (Space Grotesk, Fraunces, Fredoka, Caveat, Inter, JetBrains Mono, Atkinson Hyperlegible Next) are licensed under the [SIL Open Font License 1.1](https://openfontlicense.org); the licences of the last three are in [docs/licencje](docs/licencje). Icon sources are listed in [docs/zrodla-grafik.md](docs/zrodla-grafik.md).
