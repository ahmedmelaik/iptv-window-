# Badboda IPTV for Windows

The Windows version of [Badboda IPTV](https://github.com/ahmedmelaik/badboda-Iptv): an IPTV player for
Xtream Codes accounts and M3U playlists, with the same look as the Android app
(dark "Afterglow" glass theme, light neumorphic theme, AMOLED black; Ubuntu + Noto Kufi Arabic fonts; Arabic and English).

## Download

Open **Releases** and take the newest build:

- `Badboda-IPTV-x.y.z-setup.exe` or `.msi`: normal install (Start menu + desktop shortcut).
- `Badboda-IPTV-x.y.z-portable.zip`: unzip and run `Badboda IPTV.exe`, no install.

The app is not signed yet, so Windows SmartScreen may warn: *More info → Run anyway*.

## Features

- Xtream Codes (server, username, password) and M3U (link or file from the PC).
- Live TV with categories, search, favorites, EPG now / next (Xtream), recent channels.
- Movies and series: categories, sort, poster grid, details page (TMDB info when a token is set),
  seasons and episodes with watched / resume marks, continue watching.
- Player (VLC inside the app, nothing else to install): seek bar, ±10 s, audio tracks, subtitles,
  speed, picture size, channel list, next-episode countdown, full screen, resume where you stopped.
- Keyboard: `Space` play/pause · `←/→` seek (live: channel) · `↑/↓` volume · `PgUp/PgDn` channel ·
  number keys jump to a channel · `C` channel list · `F`/`F11`/double-click full screen · `M` mute · `Esc` back.

## Build

Kotlin + Compose Multiplatform (desktop), vlcj, Coil 3, OkHttp, kotlinx.serialization. JDK 17.

```
./gradlew run                      # needs VLC 64-bit installed, or VLC files in vlc/windows
./gradlew packageMsi packageExe    # installers (on Windows)
./gradlew shots                    # off-screen screenshots of the main screens (demo playlist)
```

CI (`.github/workflows/build.yml`) downloads VLC, bundles it, builds the installers and publishes a release
on every push to `main`. Pushing any other branch runs `screenshots.yml`.

The optional `TMDB_TOKEN` repository secret builds in a TMDB token for movie / episode info.

Data (playlists, favorites, positions, settings) lives in `%APPDATA%\Badboda IPTV`.

Badboda IPTV is only a media player. It doesn't provide or include any channels or content.
VLC is © VideoLAN and is distributed under the GPL / LGPL (see `VLC-COPYING.txt` in the app folder).
