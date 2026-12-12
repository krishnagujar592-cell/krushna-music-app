# Krushna Music

An offline music player for Android by **Krushna Narayan Gujar Patil**.

Krushna Music plays the songs already saved on your phone. No account, no internet, no uploads.

## Features

- **Offline library** – reads your phone's audio files through MediaStore
- **Free songs included** – legal, free recordings (Marathi, Hindi, Tamil, English) packed inside the APK, no internet needed
- **Background playback** – keeps playing when you leave the app
- **Notification & lock-screen controls** – play, pause, next, previous, seek
- **Songs, Folders and Playlists** tabs with instant search
- **Favourites** – tap the heart on any song
- **Playlists** – create, rename, delete, add songs, remove songs
- **Equalizer** – presets and per-band control (attached to the live audio session)
- **Sleep timer** – stop after 5/10/15/30/45/60 minutes or at the end of the song
- **Shuffle and repeat** modes
- **Automatic cover art** from album art or embedded artwork

## Build

The APK is built and signed by GitHub Actions on every push to `main`:

- Workflow: `.github/workflows/build-apk.yml`
- Artifact: `Krushna-Music-v1.1.apk`
- Release: `v1.1`

## Tech

- Java + XML views, Material 3 dark theme
- `minSdk 24`, `targetSdk 35`
- AndroidX Media3 (ExoPlayer + MediaSessionService)
- SharedPreferences for favourites and playlists
- `android.media.audiofx.Equalizer` for the equalizer

## Free songs (bundled)

17 tracks ship inside `app/src/main/assets/free_music`, so the app has music to play
even before you add your own. All are free / public-domain recordings from
[archive.org](https://archive.org):

| Language | Tracks | Source / licence |
| --- | --- | --- |
| Marathi | 7 | Pasayadaan (SUVRATSUT, CC BY-ND 3.0), Gunj Pritiche (public domain), Rainbow Record natya sangeet (public domain, Suresh Chandvankar) |
| Hindi | 4 | Vintage 1948–49 film songs, VintageSense Indian Music Collection (CC BY-NC-ND 3.0) |
| Tamil | 2 | K. B. Sundarambal, M. S. Subbulakshmi (78 rpm, public domain) |
| English | 4 | Scott Joplin, Original Dixieland Jass Band, Harry Raderman's Jazz Orchestra (public domain) |

Audio is normalised to mono 80 kbps MP3 to keep the APK small. Long-press the
**Free songs** chip inside the app to see the credits.
