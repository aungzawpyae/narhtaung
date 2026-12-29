# Nar Htaung — build plan

> Status (2026-12-29): **M1–M5 + M7 code ရေးပြီး** — build၊ unit test (23)၊ lint အောင်တယ်။ **ဖုန်းအစစ်ပေါ်မှာ တစ်ခုမှ မစမ်းရသေးဘူး** (ဖုန်း မချိတ်ရသေးလို့) — extractor၊ download၊ background playback အကုန် ဖုန်းပေါ်မှာ စစ်ဖို့ ကျန်။ M6 (members engine) နဲ့ M8 (signed release) မစရသေးဘူး။
> UI mockup: အောက်က ပုံ၊ screen တစ်ခုချင်းစီက §6 မှာ (`docs/ui/`)

![NarHtaung UI overview: Home, Browse, Library, Playlist, Player, Settings](ui/overview.png)

## 1. ဘာဆောက်မလဲ

**Nar Htaung** (နားထောင်) — open-source Android app။ Video link တစ်ခုကို paste (သို့) Share လုပ်ရင် **audio ပဲ** download လုပ်ပြီး၊ screen ပိတ်ထားလည်း offline နားထောင်လို့ရတယ်။

### ပါမယ့်အရာ (v1)

- Streaming — download မလုပ်ဘဲ **Play now** နဲ့ တိုက်ရိုက်ဖွင့် (screen ပိတ်ထားလည်း ရ)၊ library ထဲမှာ "Not downloaded" အနေနဲ့ ကျန်ပြီး နောက်မှ download လုပ်လို့ရ (2026-12-29 ထပ်ထည့်)
- Browse — app ထဲက browser နဲ့ video site ကို ပုံမှန်အတိုင်း ဖွင့်၊ ရှာ၊ video page ရောက်ရင် **Download audio** ခလုတ် ပေါ်
- Link ထည့်တာ — Library ရဲ့ `＋` ထဲ paste နဲ့၊ video app ရဲ့ Share menu ကနေ
- Playlists — ကိုယ်တိုင်ဆောက်၊ track ထည့်/ဖြုတ်/အစီအစဉ်ပြောင်း၊ Play / Shuffle၊ queue
- Audio-only download (M4A)၊ network ပြတ်ရင် resume
- Home — playlist shortcut၊ Continue listening၊ audio list (Favourites / Most played / Recent)
- Favourites — ♥ နှိပ်ပြီး မှတ်၊ auto playlist အနေနဲ့လည်း ပေါ်
- Login — Browse tab ထဲမှာပဲ site ကို sign in ဝင်၊ **members-only video** တွေ download (ကိုယ်ဝယ်ထားတဲ့ membership အတွက်ပဲ)
- Library — Playlists / Tracks / Downloading tab
- Background playback — notification၊ lock screen၊ headset ခလုတ်
- ရပ်ခဲ့တဲ့နေရာကနေ ဆက်ဖွင့်တာ (track တစ်ခုချင်းစီ)
- Speed 0.75–2×၊ ±15 s / +30 s skip၊ sleep timer

### မပါတဲ့အရာ (v1)

- YouTube playlist တစ်ခုလုံးကို တစ်ချက်တည်းနဲ့ import လုပ်တာ
- Device ကြား sync, cloud backup
- Play Store release — Play policy က downloader ကို ခွင့်မပြုလို့ မတင်ဘူး။ Source နဲ့ APK ကို GitHub မှာ open source (GPL-3.0) အနေနဲ့ ထုတ်မယ်

## 2. Stack

ဒီ repo က workspace default (Laravel) နဲ့ မတူဘူး — **Kotlin only, pure native**။

| အပိုင်း | သုံးမယ့်အရာ | မှတ်ချက် |
|---|---|---|
| Language | Kotlin | Flutter / React Native / Rust မပါ (WebView က Browse tab အတွက်ပဲ၊ app UI က Compose) |
| UI | Jetpack Compose + Material 3 | dark theme တစ်ခုတည်း |
| Navigation | Navigation Compose | bottom nav ၃ tab + Playlist, Player |
| Player | Media3 — ExoPlayer + `MediaSessionService` | background audio |
| Extractor | NewPipeExtractor | JVM library၊ `resolve(url)`၊ public video |
| Extractor (members) | **M6 မှာ စမ်းပြီးမှ ဆုံးဖြတ်** | အစီအစဉ်: ① NewPipeExtractor + browser cookies → ② Mac/server က ဆွဲပေး → ③ youtubedl-android (`yt-dlp`, Python) |
| Browser + login | Android `WebView` + `CookieManager` | Browse tab — site ရဲ့ ကိုယ်ပိုင် page ကို ဖွင့်၊ login လည်း အဲဒီထဲမှာပဲ |
| Secret storage | Android Keystore + encrypted file | session cookies သိမ်းဖို့ |
| HTTP | OkHttp | Range request နဲ့ resume |
| Download job | WorkManager (foreground) | app ပိတ်လည်း ဆက်ဆွဲ |
| DB | Room | tracks + position |
| Image | Coil | thumbnail |
| DI | manual (`AppContainer`) | Hilt မလိုလောက်အောင် သေးတယ် |
| SDK | min 26 (Android 8.0)၊ target 36၊ compile 37.2 | AGP 9.5.3၊ Kotlin 2.5.0၊ Gradle 9.9.4၊ JDK 17 |

**Members video အတွက် engine ကို မဆုံးဖြတ်ရသေးဘူး။** Python (`yt-dlp`) ထည့်ရင် APK ~50 MB+ ဖြစ်ပြီး "Kotlin only" မဟုတ်တော့လို့ နောက်ဆုံးရွေးစရာအဖြစ်ပဲ ထားတယ်။ M6 မှာ အပေါ့ဆုံးကနေ စမ်းမယ် (§8)။

Rust မသုံးတဲ့အကြောင်း: extractor က Kotlin/Java ဘက်မှာ ပိုခိုင်တယ်၊ download က network-bound မို့ Rust နဲ့ မမြန်လာဘူး၊ NDK build မလိုတော့ APK သေးပြီး build မြန်တယ်။

## 3. Architecture

```
┌─────────────────────────── app (Kotlin) ───────────────────────────┐
│                                                                    │
│  ui/            Home · Browse · Library · Playlist · Player        │
│     │           (Compose + ViewModel, StateFlow)                   │
│     ▼                                                              │
│  data/          Track/PlaylistRepository ──▶ Room (DAOs)           │
│     ▲                    ▲                                         │
│     │                    │                                         │
│  download/      DownloadWorker ──▶ OkHttp ──▶ files/audio/*.m4a    │
│     ▲                                                              │
│     │                                                              │
│  extract/       Extractor (interface): resolve(url, session?)      │
│                   ├─ NewPipeExtractorImpl   (public; + cookies)    │
│                   └─ members fallback       (M6 မှာ ဆုံးဖြတ်)        │
│                                                                    │
│  browse/        BrowseScreen (WebView) ──▶ SessionStore (encrypted)│
│                                                                    │
│  playback/      PlaybackService (MediaSessionService + ExoPlayer)  │
│                   └─ position → TrackRepository (5 s တစ်ခါ)         │
└────────────────────────────────────────────────────────────────────┘
```

**စည်းမျဉ်း:** UI က `extract/` နဲ့ `download/` ကို တိုက်ရိုက်မခေါ်ဘူး — Repository ကနေပဲ သွားတယ်။ Extractor ကို အစားထိုးရရင် (ဥပမာ ကိုယ်ပိုင် server) `extract/` တစ်နေရာပဲ ပြောင်းရမယ်။

## 4. Flow

### 4.1 Link ထည့် → download

```
Browse tab ──▶ video page ရောက် ──▶ "Video found" panel ပေါ်
        │                                   │ Download audio
Paste link / Share intent ──────────────────┤
                                            ▼
                         Extractor.resolve(url, session?)
                         │
                         ├─ OK   → title, channel, duration, thumbnail, audioUrl, size
                         └─ fail → error message ပြ (retry ခလုတ်)
                         ▼
                  Room: Track(status = QUEUED)
                                             │
                                             ▼
                                   DownloadWorker (foreground)
                                             │
                    ┌────────────────────────┼────────────────────────┐
                    ▼                        ▼                        ▼
              progress update          network ပြတ်             ပြီးသွား
              (Room → UI)        WorkManager retry + Range     status = READY
                                 resume (ပြီးသားနေရာကနေ)        thumbnail သိမ်း
```

### 4.2 နားထောင်တာ

```
Track tap / playlist Play ──▶ MediaController.setMediaItems(queue) + seekTo(savedPosition)
                              │
                              ▼
                     PlaybackService (ExoPlayer)
                              │
        ┌─────────────────────┼─────────────────────┐
        ▼                     ▼                     ▼
  notification /        5 s တစ်ခါ               track ပြီး
  lock screen /         position သိမ်း           finished = true
  headset controls                              → queue ထဲက နောက် track
```

Queue = ဖွင့်ခဲ့တဲ့နေရာရဲ့ track list (playlist တစ်ခု၊ သို့ All downloads)။ Shuffle က queue ကိုပဲ ရောတယ်၊ playlist ရဲ့ အစီအစဉ်ကို မပြောင်းဘူး။

### 4.3 Browse, login, members-only download

```
Browse tab (WebView) ──▶ site ရဲ့ ကိုယ်ပိုင် page မှာ sign in ဝင် (တစ်ခါပဲ)
        │
        ▼
ရှာ / subscriptions / channel ရဲ့ Members tab ကြည့်
        │
        ▼
URL က video page ဖြစ်သွား ──▶ app က video id ကို URL ကနေ ဖတ် ──▶ "Video found" panel
        │ Download audio
        ▼
resolve(url, session)
        │
        ├─ public video ──────────▶ NewPipeExtractor (cookies မသုံး)
        │
        └─ members-only ─────────▶ signed in?
                                     ├─ yes → members engine (M6 မှာ ရွေး) + session cookies ──▶ audioUrl
                                     └─ no  → "Sign in in the Browse tab" ပြ
```

App က web page ရဲ့ အကြောင်းအရာကို မပြင်ဘူး၊ မဖတ်ဘူး — URL ကိုပဲ ကြည့်ပြီး video id ထုတ်တယ်။ Download panel က app ရဲ့ ကိုယ်ပိုင် UI၊ page အပေါ်မှာ မထပ်ဘူး။

စည်းမျဉ်း:

- **Password ကို app က ဘယ်တော့မှ မမြင်ဘူး၊ မသိမ်းဘူး။** WebView ထဲမှာ site ရဲ့ page ကပဲ ကိုင်တယ်။ App က login ပြီးတဲ့ session cookies ကိုပဲ သုံးတယ်။
- Download အတွက် ထုတ်သိမ်းတဲ့ cookies ကို encrypt လုပ်ပြီး app-private storage မှာပဲ ထား၊ backup ထဲ မပါအောင် (`allowBackup=false`)၊ log ထဲ မထုတ်၊ ဘယ် server ကိုမှ မပို့။
- Public video တွေအတွက် cookies ဘယ်တော့မှ မသုံးဘူး — account ကို automated traffic နဲ့ မလိုအပ်ဘဲ မထိအောင်။
- Session ကုန်ရင် (download မှာ auth error) "Sign in again" ပြ၊ အလိုအလျောက် ပြန်မဝင်ဘူး။
- Settings ▸ Sign out = WebView cookies + SessionStore နှစ်ခုလုံး ဖျက်။
- **Fallback:** site က WebView sign-in ကို ပိတ်ရင် (ဖြစ်တတ်တယ်) Settings ▸ Import cookies file နဲ့ desktop browser က export လုပ်ထားတဲ့ `cookies.txt` ကို ထည့်လို့ရတယ်။

Members engine ရွေးမယ့် အစီအစဉ် (M6၊ အပေါ့ဆုံးကနေ):

1. **NewPipeExtractor + browser cookies** — dependency အသစ်မပါ၊ APK မတိုး။ Library က login ကို တရားဝင် မထောက်ပံ့လို့ ရမရ စမ်းရမယ်။
2. **Mac/server က ဆွဲပေး** — Mac ပေါ်က ရှိပြီးသား script က members video ကို ဆွဲ၊ ဖုန်းက Wi-Fi ကနေ ကူးယူ။ အိမ်မှာ ကြိုဆွဲပြီး bus ပေါ်မှာ နားထောင်တဲ့ သုံးပုံနဲ့ ကိုက်တယ်။
3. **youtubedl-android (`yt-dlp`)** — ဖုန်းတစ်လုံးတည်းနဲ့ ဖြစ်ရမယ်ဆိုမှ။ အသေချာဆုံး၊ အလေးဆုံး (APK +40 MB ခန့်၊ စတာ နှေး)။

### 4.4 Playlist

```
Library ▸ New playlist ──▶ နာမည်ပေး ──▶ Room: Playlist
Track ရဲ့ ⋮ / Player ရဲ့ ＋ ──▶ "Add to playlist" sheet ──▶ Room: PlaylistTrack(position)
Playlist screen ──▶ drag နဲ့ အစီအစဉ်ပြောင်း · swipe နဲ့ ဖြုတ် · Play · Shuffle
```

Track တစ်ခုက playlist အများကြီးထဲ ပါလို့ရတယ် — ဖိုင်က တစ်ခုတည်းပဲ။ Playlist ကနေ ဖြုတ်တာက ဖိုင်ကို မဖျက်ဘူး။

## 5. Data model

`tracks` table (Room):

| Column | Type | ဘာလဲ |
|---|---|---|
| `id` | TEXT PK | video id |
| `title` | TEXT | |
| `channel` | TEXT | |
| `durationMs` | INTEGER | |
| `sourceUrl` | TEXT | မူရင်း link (ပြန်ဆွဲဖို့) |
| `fileName` | TEXT? | `files/audio/<id>.m4a`၊ မပြီးသေးရင် null |
| `thumbName` | TEXT? | `files/thumbs/<id>.jpg` |
| `sizeBytes` | INTEGER | စုစုပေါင်း |
| `downloadedBytes` | INTEGER | resume အတွက် |
| `status` | TEXT | `QUEUED` · `DOWNLOADING` · `READY` · `FAILED` |
| `error` | TEXT? | နောက်ဆုံး error |
| `positionMs` | INTEGER | ရပ်ခဲ့တဲ့နေရာ |
| `finished` | INTEGER (bool) | အဆုံးထိ နားထောင်ပြီး |
| `addedAt` | INTEGER | Recent sort အတွက် |
| `isFavourite` | INTEGER (bool) | ♥ |
| `playCount` | INTEGER | Most played အတွက် — track ရဲ့ 50% ကျော် နားထောင်မှ +1 |
| `lastPlayedAt` | INTEGER? | Continue listening sort အတွက် |

`playlists` table: `id` (INTEGER PK)၊ `name`၊ `createdAt`၊ `lastPlayedAt` (Library sort အတွက်)။

`playlist_tracks` table: `playlistId` + `trackId` (composite PK, FK နှစ်ခုလုံး `ON DELETE CASCADE`)၊ `position` (အစီအစဉ်)။

"All downloads" နဲ့ "Favourites" က table ထဲမှာ မရှိဘူး — query လုပ်တဲ့ auto playlist တွေပဲ (`status = READY`၊ `isFavourite = 1`)။ "Most played" က `playCount` အများဆုံးကနေ စီတာ — ကိုယ့်ဖုန်းထဲက နားထောင်မှုပဲ၊ YouTube ရဲ့ view count မဟုတ်ဘူး။ Playlist cover က ပထမ track ၄ ခုရဲ့ thumbnail ကို mosaic လုပ်တာ။

`tracks` မှာ `membersOnly` (bool) column ထပ်ထည့် — badge ပြဖို့နဲ့ ပြန်ဆွဲရင် ဘယ် extractor သုံးရမလဲ သိဖို့။

Session (encrypted file, DB ထဲ မဟုတ်): cookies၊ `accountLabel` (ပြဖို့ email)၊ `checkedAt`။

Settings (DataStore): `wifiOnly`၊ `playbackSpeed`၊ `skipBackSec`၊ `skipForwardSec`။

## 6. Screens

Dark ground `#101216`၊ accent `#F2A33A`၊ heading font Space Grotesk၊ body Inter။ Music app တွေရဲ့ အခြေခံပုံစံ (bottom nav + mini-player + playlist) ကို သုံးထားပေမယ့် look က NarHtaung ရဲ့ ကိုယ်ပိုင်ပဲ။

| 1 · Home | 2 · Browse | 3 · Library |
|---|---|---|
| <img src="ui/1-home.png" width="250" alt="Home: playlist shortcuts, continue listening cards, recently added, mini-player, bottom navigation"> | <img src="ui/2-browse.png" width="250" alt="Browse: in-app browser with address bar, web page area, and a Video found panel with Download audio"> | <img src="ui/3-library.png" width="250" alt="Library: playlists tab with All downloads, user playlists and New playlist"> |

| 4 · Playlist | 5 · Player | 6 · Settings |
|---|---|---|
| <img src="ui/4-playlist.png" width="250" alt="Playlist: cover, Play and Shuffle buttons, numbered track list"> | <img src="ui/5-player.png" width="250" alt="Player: artwork, favourite and add to playlist, scrubber, controls, speed, sleep timer and queue"> | <img src="ui/6-settings.png" width="250" alt="Settings: account sign-in state, members-only downloads, download and playback options"> |

ပုံတွေက `docs/ui/` ထဲမှာ (390×844 @2x)။ Mockup ပြင်ရင် ပုံတွေကိုလည်း ပြန်ထုတ်ရမယ်။

Bottom nav (Home · Browse · Library) နဲ့ mini-player က Player screen ကလွဲရင် screen တိုင်းမှာ ပါတယ်။

| Screen | Element | အလုပ် |
|---|---|---|
| **Home** | Shortcut tiles (2×2) | Favourites + All downloads + နောက်ဆုံးဖွင့်ခဲ့တဲ့ playlist ၂ ခု |
| | Continue listening | မပြီးသေးတဲ့ track တွေ၊ progress နဲ့ ကျန်ချိန် — tap = ရပ်ခဲ့တဲ့နေရာက ဆက် |
| | Audio list + chips | Favourites · Most played · Recent ကြား ပြောင်း၊ row = tap ရင်ဖွင့်၊ ♥ = favourite ထည့်/ဖြုတ် |
| **Browse** | Address bar + back / reload | ပုံမှန် browser လို၊ `Signed in` = login အခြေအနေ (tap = Settings) |
| | Web page area | site ရဲ့ page အစစ် — ရှာ၊ login ဝင်၊ Members tab ကြည့် |
| | Video found panel | video page ရောက်မှ ပေါ် — title, duration, size, `Members` badge၊ **Download audio** |
| **Library** | Chips: Playlists · Tracks · Downloading | view ပြောင်း |
| | Playlist row | tap = Playlist screen၊ long-press = Rename / Delete |
| | `＋` | New playlist (သို့) Paste link |
| **Playlist** | Play · Shuffle | queue ကို ဒီ playlist နဲ့ အစားထိုး |
| | Track row | tap = ဖွင့်၊ `⋮` = Remove / Add to another playlist / Delete download၊ drag = အစီအစဉ်ပြောင်း |
| | Add tracks | Browse သွား (သို့) library ထဲက ရွေး |
| **Player** | Artwork, title, channel, ♥, `＋` | ♥ = favourite၊ `＋` = Add to playlist |
| | Scrubber | elapsed / remaining |
| | Prev · −15 · Play/Pause · +30 · Next | |
| | Speed · Sleep timer · Queue | bottom sheet နဲ့ ရွေး |
| **Settings** | Account card | Signed in + email၊ Check session၊ Sign out (cookies ဖျက်) — sign in ကတော့ Browse tab ထဲမှာ |
| | Downloads | Wi-Fi only၊ storage၊ Import cookies file (fallback sign-in) |
| | Playback | skip seconds၊ default speed |

## 7. Folder structure

```
narhtaung-app/
├── CLAUDE.md                     stack + commands (M0 မှာ ရေးမယ်)
├── docs/plan.md                  ဒီဖိုင်
├── settings.gradle.kts
├── build.gradle.kts
├── gradle/libs.versions.toml     dependency version အားလုံး ဒီမှာ
└── app/src/main/
    ├── AndroidManifest.xml
    └── kotlin/mm/za/narhtaung/
        ├── NarHtaungApp.kt             Application + AppContainer
        ├── MainActivity.kt       nav host + share intent
        ├── ui/{home,browse,library,playlist,player,settings,theme}/
        ├── browse/               BrowseScreen (WebView), VideoUrlDetector, SessionStore
        ├── data/                 Track, Playlist, PlaylistTrack, DAOs, NarHtaungDatabase, repositories
        ├── extract/              Extractor, NewPipeExtractorImpl (+ members engine, M6)
        ├── download/             DownloadWorker
        └── playback/             PlaybackService
```

App နာမည် **Nar Htaung** (နားထောင်)၊ project/folder `narhtaung-app`၊ package id `mm.za.narhtaung`။ (2026-12-29 အထိ `AzNar` / `aznar-app` လို့ ခေါ်ခဲ့တယ်။)

## 8. Milestones

| # | အလုပ် | ပြီးတယ်လို့ သတ်မှတ်ချက် |
|---|---|---|
| **M0** ◐ | Tools၊ Gradle project၊ theme၊ bottom nav shell (tab ၃ ခု placeholder) | ဖုန်းပေါ်မှာ app ပွင့်တယ် — **build ပြီး၊ ဖုန်းပေါ် စမ်းဖို့ ကျန်** |
| **M1** ◐ | Room (tracks + playlists)၊ bottom nav၊ Home + Library screen (fake data) | Tab ၃ ခု ကူးလို့ရ၊ playlist ဆောက်/ဖျက်ရ |
| **M2** ◐ | Browse tab (WebView + video URL detect) + Extractor `resolve` | Browser ထဲမှာ public video page ဖွင့်ရင် Video found panel ပေါ်၊ title + size ပြ (ဖုန်းအစစ်ပေါ်မှာ) |
| **M3** ◐ | DownloadWorker + resume | Airplane mode ဖွင့်ပိတ်လုပ်လည်း ဖိုင် ပြီးအောင်ကျတယ် |
| **M4** ◐ | PlaybackService + queue + mini-player + Player screen | Screen ပိတ်ထားလည်း ဖွင့်တယ်၊ notification control ရတယ် |
| **M5** ◐ | Playlist screen — add / remove / reorder၊ Play / Shuffle၊ Favourites + play count | Playlist တစ်ခုလုံး အစီအစဉ်အတိုင်း ဆက်တိုက်ဖွင့်တယ် |
| **M6** | Login + members download — engine ကို ①→②→③ အစီအစဉ်နဲ့ စမ်း (§4.3)၊ SessionStore၊ Settings screen | Sign in ဝင်ပြီး members-only video တစ်ခု ဆွဲလို့ရ၊ Sign out ရင် cookies ပျောက် |
| **M7** ◐ | Resume position၊ speed၊ sleep timer၊ Share intent | App kill ပြီး ပြန်ဖွင့်ရင် ရပ်ခဲ့တဲ့နေရာက ဆက်တယ် |
| **M8** | Polish၊ icon၊ signed release APK | ဖုန်းမှာ install ပြီးပြီ |

◐ = code ရေးပြီး၊ build + unit test အောင်၊ "ပြီးတယ်လို့ သတ်မှတ်ချက်" ကို ဖုန်းအစစ်ပေါ်မှာ စစ်ဖို့ ကျန်။

Plan နဲ့ ကွဲနေတာ (2026-12-29):

- M1 မှာ fake data မထည့်ဘူး — download pipeline အစစ်နဲ့ပဲ ဖြည့်တယ်။
- Playlist အစီအစဉ်ပြောင်းတာ drag မဟုတ်သေးဘူး — track ရဲ့ `⋮` ▸ Move up / Move down။ Swipe နဲ့ ဖြုတ်တာလည်း `⋮` ▸ Remove။
- Home က mockup ရဲ့ chip + list ပုံစံ မဟုတ်တော့ဘူး — quick-access tile တွေနဲ့ ဘေးတိုက်ဆွဲရတဲ့ shelf တွေ (Continue listening / Recently added / Your playlists / Most played)။ `docs/ui/1-home.png` နဲ့ `2-browse.png` ကို ပြင်ပြီး၊ `overview.png` က အဟောင်းပဲ ရှိသေးတယ်။
- Font က system default — Space Grotesk / Inter မထည့်ရသေးဘူး (M8)။
- Settings မှာ Account card က signed in / Sign out ပဲ — Check session၊ Import cookies file၊ SessionStore က M6။
- Members-only video ကို Browse မှာ တွေ့ရင် "not supported yet" ပြတယ်။

M2 (extractor) နဲ့ M6 (members engine) က risk အများဆုံး။ M2 ကို စောစောစမ်းမယ်။ M6 ရဲ့ ① ကို M2 ပြီးတာနဲ့ ၁–၂ နာရီ spike လုပ်ကြည့်လို့ရတယ် — ရမရ စောစောသိရင် plan ကို စောစောပြင်နိုင်တယ်။ M2 မအောင်ရင် §10 ရဲ့ fallback ကို ဆုံးဖြတ်ပြီးမှ ဆက်မယ်။

## 9. Testing

- **Unit (JVM):** Repository filter/sort၊ playlist reorder (`position`)၊ queue + shuffle၊ download resume logic (MockWebServer နဲ့ Range request)၊ position save rule
- **Instrumented:** Room DAO၊ Library screen Compose test
- **Manual (ဖုန်းအစစ်):** extractor၊ background playback၊ headset ခလုတ်၊ airplane mode resume — emulator နဲ့ မယုံရဘူး

Extractor ကို network test နဲ့ CI မှာ မစစ်ဘူး (YouTube ပြောင်းတိုင်း ကျမယ်) — `Extractor` interface ကို fake နဲ့ စစ်တယ်။

## 10. Risks

| Risk | ဖြစ်နိုင်ခြေ | ဘာလုပ်မလဲ |
|---|---|---|
| YouTube ပြောင်းလို့ extractor ပျက် | မြင့် (တစ်နှစ် အကြိမ်အနည်းငယ်) | NewPipeExtractor version တင်၊ `gradle/libs.versions.toml` တစ်ကြောင်းပဲ ပြင်ရ |
| Bot check ("Sign in to confirm…") | အလယ်အလတ် | ဒီ Mac ပေါ်မှာ cookies မပါရင် ဖြစ်ခဲ့တယ်။ ဖုန်း IP မှာ အများအားဖြင့် မဖြစ်ဘူး။ ဖြစ်ရင် fallback ကို သုံး |
| Extractor လုံးဝ မရတော့ | နိမ့် | **Fallback:** ကိုယ်ပိုင် server မှာ `yt-dlp` + API သေးသေး၊ `extract/` ကိုပဲ အစားထိုး |
| Android က background service သတ် | နိမ့် | Media3 `MediaSessionService` က foreground service မို့ ခံနိုင်တယ်၊ ဖုန်းအစစ်မှာ စစ် |
| WebView sign-in ကို provider က ပိတ် ("this browser or app may not be secure") | အလယ်အလတ် | Import cookies file fallback (§4.3) |
| Login account ကို automated download ကြောင့် ကန့်သတ်ခံရ | နိမ့်–အလယ် | Cookies ကို members video အတွက်ပဲ သုံး၊ တစ်ခါ တစ်ဖိုင်ပဲဆွဲ၊ ဖြစ်နိုင်ရင် main account မဟုတ်တဲ့ membership account သုံး |
| Session cookies ပေါက်ကြား | နိမ့် | Keystore encryption၊ backup ပိတ်၊ log မထုတ်၊ ဖုန်းအပြင် မပို့ |
| Members engine ① နဲ့ ② မရ | မသိသေး | ③ `yt-dlp` (Python) — APK ကြီး၊ စတာ နှေး၊ ဒါပေမယ့် အသေချာဆုံး |
| Browse tab မှာ site ရဲ့ ကြော်ငြာ ပေါ်၊ RAM ပိုစား | မြင့် | လက်ခံတယ် — browser က ရှာဖို့/login ဖို့ပဲ၊ နားထောင်တာက native player |
| YouTube ToS | — | Play Store မတင်။ Open source (GPL-3.0) အနေနဲ့ GitHub မှာပဲ ထုတ်၊ README မှာ disclaimer ထည့် — သုံးသူက ကိုယ်ကြည့်ခွင့်ရှိတဲ့ content အတွက်ပဲ သုံးရမယ် |

## 11. စမတိုင်ခင် လိုတာ

- [ ] ဒီ plan + UI mockup ကို အတည်ပြု
- [ ] ဖုန်းရဲ့ Android version၊ USB debugging ဖွင့်
- [x] Tools: JDK 17၊ Android SDK (platform 37.2)၊ Gradle 9.9.4 — ရှိပြီး/သွင်းပြီး
- [x] `~/workspace/projects/nar/` (မှားစခဲ့တဲ့ macOS ဖိုင်တွေ) ဖျက်ပြီး
- [x] နာမည်: NarHtaung / `narhtaung-app` / `mm.za.narhtaung`
