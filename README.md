# launchpad

Prywatny, minimalistyczny launcher na Androida z notatką zawsze widoczną na ekranie głównym.

To **zmodyfikowany, nieoficjalny fork** [Scratchpad Launchera](https://github.com/mstcgalis/scratchpad-launcher) (Daniel Gális), który sam jest forkiem [Olaunchera](https://github.com/tanujnotes/Olauncher) (tanujnotes). Nie jest powiązany z ich autorami ani przez nich wspierany. Szczegóły: [Pochodzenie i podziękowania](#pochodzenie-i-podziękowania).

Poniższy opis funkcji pochodzi ze Scratchpad Launchera (po angielsku) i odpowiada stanowi, od którego zaczął się fork.

## Why

Sometimes you just want to write something down and have it always visible, without opening any app. This is a fork of [Olauncher](https://github.com/tanujnotes/Olauncher), a minimal, ad-free Android launcher, with the app grid cut down and a persistent scratchpad put in its place.

It's for anyone who keeps a shopping list, a phone number, or today's three tasks in their head because opening a notes app feels like too much.

## Features

### The note

- **Always open** — unlock and start typing. Saved as you type, survives reboots.
- **Markdown that hides itself** — `# headings`, `**bold**`, `*italic*`, `<u>underline</u>`, `~~strike~~`, `==highlight==`, `` `code` ``, `[links](url)`, nested `- lists`, `#tags`, `@mentions`. The marks stay hidden until you tap to edit.
- **Tickable to-dos** — write `- [ ]`, tap to tick it.
- **Tappable** — web links, emails, `+421…` phone numbers, and `intent://` links that launch an app straight from the note.
- **Sized by hand** — pinch to zoom the text, or pick font, size, line spacing and accent colour in Settings.
- **Optional toolbar** — formatting buttons above the keyboard, off by default.
- **Pages** — up to 5 notes (Settings → Scratchpad) and paged home apps (Settings → Home screen).

### The apps

- **Type to launch** — swipe up, type a few letters, the app opens as soon as one match is left.
- **Small, fixed list** — a handful of apps, names not icons. Rename, hide, align, set columns and spacing.
- **Gestures** — double tap to lock · swipe left/right to open two apps · swipe down for notifications or search.
- **Multi-profile** — works with dual apps, work profile and private space.

### The look

- **Clock and date** — their own fonts and sizes, at the top or hidden; optional app widget and screen-time counter.
- **Easy to read** — separate sizes for the note and the launcher, light / dark / system theme, any text colour.
- **Any wallpaper** — optional wallpaper dim keeps the note legible over busy backgrounds.
- **E-ink friendly** — e-reader screens are detected and animations dropped.

### Your data

- **Local by default** — the note lives in app storage, outside Android's cloud backup. Nothing leaves unless you say so.
- **Sync as `scratchpad.md`** — point it at a folder (Obsidian vault, Syncthing dir) and it stays in sync both ways. [Details](#backup-and-restore).
- **One-file backup** — note, apps and settings out to a file you choose, and back in again.

## Privacy

No accounts, no analytics, no ads, and no network calls except links you tap yourself. Scratchpad text is stored locally in its own preferences file and excluded from Android auto-backup, so it never leaves the device unless you turn on folder sync yourself.

The optional accessibility service is used only for double-tap-to-lock. It's off by default and collects nothing.

## Development

Single Gradle module, built with [`just`](https://github.com/casey/just): `just build`, `just test`, `just lint`, `just run` (install on a connected device).

## Backup and restore

- **One-off file**: **Settings → Back up** saves everything to a file of your choosing (default `scratchpad-launcher-backup.json`): every note page, home apps and their renames, hidden apps, drawer renames and all settings. **Restore** loads such a file (up to 1 MB) after asking you to confirm, replacing all of it. A plain text file replaces just the first page, unless it has `# Page 2` … `# Page 5` headings (a copy of `scratchpad.md`), which restore every page. The sync folder is not included, since its permission is tied to the device.
- **Continuous**: **Settings → Sync folder** keeps every note page in one `scratchpad.md` in a folder, updated when you leave the launcher, and picks up edits made from outside (Syncthing, Obsidian, etc.) within a few seconds. Page 1 comes first; each further page starts with a `# Page 2`, `# Page 3`, … line, which you can also use to type on that page from a computer. Deleting or renaming such a line moves its text into the page above. Changes are merged page by page: if both sides changed the same page, the phone's text stays and the new lines from the file are added below it. Clearing a page clears it on both sides. Long-press to stop syncing.

## Pochodzenie i podziękowania

- [Olauncher](https://github.com/tanujnotes/Olauncher), autor [tanujnotes](https://github.com/tanujnotes): podstawa launchera (Scratchpad bazuje na wersji 6.7.19).
- [Scratchpad Launcher](https://github.com/mstcgalis/scratchpad-launcher), autor Daniel Gális: notatka na ekranie głównym i wszystko, co wokół niej powstało.

Dziękuję obu autorom. launchpad jest zmodyfikowaną wersją Scratchpad Launchera 2026.12.3, od commita [`8e50298`](https://github.com/mstcgalis/scratchpad-launcher/commit/8e502984c6bcf032cf05fb8b5e6fe8217b0edac4) z 23.12.2026. Zmiany od 25.12.2026 są w historii gita, po tagu `baseline`.

## Licencja

[GNU GPLv3](LICENSE), tak jak Olauncher i Scratchpad Launcher.

Fonty zegara (Space Grotesk, Fraunces, Fredoka, Caveat) należą do ich autorów i są na licencji [SIL Open Font License 1.1](https://openfontlicense.org). Źródła grafik: [docs/zrodla-grafik.md](docs/zrodla-grafik.md).
