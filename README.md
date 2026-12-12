# Krushna Music

An offline music player for Android by **Krushna Narayan Gujar Patil**.

Krushna Music plays the songs already saved on your phone. No account, no internet, no uploads.

## Features

- **Offline library** – reads your phone's audio files through MediaStore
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
- Artifact: `Krushna-Music-v1.0.apk`
- Release: `v1.0`

## Tech

- Java + XML views, Material 3 dark theme
- `minSdk 24`, `targetSdk 35`
- AndroidX Media3 (ExoPlayer + MediaSessionService)
- SharedPreferences for favourites and playlists
- `android.media.audiofx.Equalizer` for the equalizer
