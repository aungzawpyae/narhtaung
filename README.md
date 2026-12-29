<p align="center"><img src="docs/logo.svg" width="112" alt="Nar Htaung logo"></p>

# Nar Htaung (နားထောင်)

An Android app for listening to talks, lectures and podcasts offline. Open a video page in the built-in browser, save its **audio only**, and listen later with the screen off.

*Nar Htaung* (နားထောင်) is Burmese for "listen".

![Home, Browse, Library, Playlist, Player and Settings screens](docs/ui/overview.png)

> **Status: early pre-release.** Streaming has been tried on one phone; most of the rest has only been through unit tests. Expect rough edges. APKs are on the [Releases](https://github.com/aungzawpyae/narhtaung/releases) page.

## Features

- **Browse** — an in-app browser; when you land on a video page a panel offers *Play now* and *Download*
- **Play without downloading** — stream a video's audio straight away, with the screen off; it stays in your library so you can resume or download it later
- **Add by link** — paste a link, or use Android's Share menu from another app
- **Audio-only downloads** (M4A) that resume after a dropped connection, with an optional Wi-Fi-only mode
- **Background playback** — notification, lock screen and headset controls
- **Resume where you stopped**, per track
- **Playlists**, favourites, *Most played* and *Continue listening*
- **Playback speed** 0.75–2×, configurable skip buttons, sleep timer, queue

Not included: importing whole playlists, cloud sync.

## Build

Requires JDK 17 and the Android SDK (compile SDK 37.2, min SDK 26 / Android 8.0).

```bash
./gradlew assembleDebug   # app/build/outputs/apk/debug/app-debug.apk
./gradlew installDebug    # install on a connected device
./gradlew test            # JVM unit tests
```

## How it is built

Kotlin and Jetpack Compose (Material 3), with Room, WorkManager, Media3 and OkHttp. Stream lookup uses [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor).

```
ui/        Compose screens and ViewModels
data/      Room database, repositories, settings
extract/   Extractor interface + NewPipeExtractor implementation
download/  resumable Range-request downloader, WorkManager worker
playback/  Media3 MediaSessionService and its controller
browse/    video URL detection, WebView session helpers
```

The build plan and design notes are in [docs/plan.md](docs/plan.md) (written in Burmese).

## Privacy

- No accounts, analytics or servers — everything stays on the phone.
- If you sign in to a site in the Browse tab, that happens on the site's own page inside a WebView. The app never sees your password.
- Public videos are always fetched without your cookies.

## Disclaimer

Nar Htaung is not affiliated with or endorsed by any video platform. Downloading may be against a platform's terms of service, and laws differ between countries. Use it only for content you have the right to save, and at your own risk.

## License

[GPL-3.0-or-later](LICENSE). Nar Htaung links NewPipeExtractor, which is licensed under the GPL v3.
