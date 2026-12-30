# Blood Browser (Android)

Fast, lightweight, privacy-focused Android web browser built with **Kotlin** and **Jetpack Compose**, inspired by [`context-dot-dev/blood-browser`](https://github.com/context-dot-dev/blood-browser).

> **Note:** The upstream `context-dot-dev/blood-browser` installer (`curl ... | sh`) distributes Linux and macOS CLI binaries that cannot run directly inside Android. This project implements a native, working Android browser using Android WebView and system media/document APIs while bringing over Blood Browser's signature output modes (**Web, Markdown, HTML, JSON, Text, Screenshot, and PDF**), command-line omnibox, and live telemetry.

---

## Features

### Live Web Browsing
- **Multi-Tab & Private (Incognito) Tabs** — Grid tab switcher with live tab badges, private sessions (history, DOM storage, and third-party cookies disabled), and quick tab cleanup.
- **Smart Omnibox & CLI Commands** — Type any URL, search term (DuckDuckGo, Google, Brave Search, or Wikipedia), or Blood Browser command right in the address bar.
- **Tracker & Ad Shield** — Real-time request blocking in `WebViewClient.shouldInterceptRequest` with a live blocked-request badge and filterable **Requests & Telemetry** inspector.
- **Engine Controls** — Toggle JavaScript, Desktop Linux User-Agent, **Darken Web Pages** CSS mode, Find in Page, Bookmarks, searchable History, and Light / Dark / System themes.

### Signature Extract & Export Modes
Switch any loaded webpage instantly with one tap:
- **Web** — Live interactive rendered webpage.
- **MD** — Live DOM-to-Markdown extraction (headings, links, lists, code blocks, tables, images).
- **HTML** — Live rendered DOM HTML source with syntax highlighting.
- **JSON** — Structured metadata extraction (title, canonical, OpenGraph tags, headings, links, images, and DOM stats).
- **Text** — Clean distraction-free reader text.
- **Copy, Save & Share** — Copy to clipboard, save snapshots offline in Room (**Saved Extracts**), or share real `.md`, `.html`, `.json`, or `.txt` files via `FileProvider`.
- **Screenshot & PDF Export** — Capture the live WebView as a shareable PNG or export any webpage to PDF via Android's native `PrintManager`.

### Universal Media & File Viewer (Zero Storage Permissions)
Uses Android's **Photo Picker** and **Storage Access Framework** (`OpenDocument`)—no broad storage permissions required:
- **Videos** — In-app player with play/pause, seek bar, mute, ±10s skip, playback speed (`0.5x`–`2x`), and fullscreen HTML5 video playback while browsing.
- **Photos** — Pinch-to-zoom, pan, and double-tap zoom photo viewer.
- **Audio** — In-app audio player with play/pause, seek bar, and ±10s skip.
- **PDFs** — Native page-by-page inline PDF rendering via `PdfRenderer`.
- **Code / Text / HTML** — Scrollable monospace viewer with Copy, Share, and one-tap **Render in browser** for local `.html` files.
- **Any Other File** — File metadata card, 256-byte hex header preview, Share, and **Open with** external app launcher.
- **Web Uploads & Downloads** — Supports `<input type="file">` uploads via `onShowFileChooser`, direct media playback on media links, and background downloads via `DownloadManager`.
- **System Intents** — Open `http`/`https` links or `content://` / `file://` media and document files directly in Blood Browser from other apps.

---

## Omnibox CLI Commands

| Command | Action |
| --- | --- |
| `md example.com` / `md` | Navigate & extract Markdown (or convert current page) |
| `html example.com` / `html` | Navigate & inspect syntax-highlighted HTML |
| `json example.com` / `json` | Navigate & extract structured page JSON |
| `text example.com` / `read` | Open clean reader text view |
| `video` / `photo` / `file` | Launch zero-permission Video, Photo, or Any File picker |
| `pdf` | Export current page to PDF via PrintManager |
| `shot` | Capture & share screenshot of current page |
| `shield on` / `shield off` | Toggle real-time tracker shield |
| `js on` / `js off` | Toggle JavaScript |
| `desktop` | Toggle Desktop User-Agent |
| `incognito` / `private` | Open a new private tab |
| `net` | Open live Requests & Telemetry inspector |
| `bookmarks` / `history` / `tabs` / `settings` | Jump straight to screen |
| `clear` | Clear browsing history |

---

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose + Material Design 3 (custom **Space Grotesk**, **Inter**, and **JetBrains Mono** fonts bundled locally in `res/font/`)
- **Architecture:** MVVM with `ViewModel`, `StateFlow`, manual `AppContainer` DI
- **Local Persistence:** Room (Bookmarks, History, Saved Extracts) + Jetpack DataStore Preferences (Settings)
- **Web & Media:** Android `WebView`, `VideoView`, `MediaPlayer`, `PdfRenderer`, Coil `AsyncImage`, Android `PrintManager`, `FileProvider`, `DownloadManager`
- **Tests:** JUnit 4 + Robolectric

---

## Project Structure

```text
app/src/main/java/com/example/
├── BloodBrowserApp.kt           # Application & manual DI container
├── MainActivity.kt              # Edge-to-edge host & VIEW intent routing
├── browser/
│   ├── BrowserViewModel.kt      # Multi-tab WebView, media, downloads & state
│   ├── PageExtractors.kt        # Live JS DOM extractors (HTML/MD/JSON/Text)
│   ├── TrackerShield.kt         # Domain blocker & resource classifier
│   ├── UrlAndCommandParser.kt   # Omnibox URL & Blood CLI command parser
│   └── ExportUtils.kt           # Clipboard, FileProvider share, screenshot & PDF
├── data/
│   ├── BrowserRepository.kt     # Unified repository
│   └── local/                   # Room entities/DAOs/DB & DataStore settings
├── files/
│   └── FileInspector.kt         # Zero-permission file metadata & hex preview
├── model/
│   └── BrowserModels.kt         # Immutable UI & domain models
└── ui/
    ├── BloodBrowserRoot.kt      # Screen routing, pickers & fullscreen video
    ├── components/
    │   └── BrowserChrome.kt     # Omnibox, mode tabs, find bar & menu sheet
    ├── screens/
    │   ├── HomeScreen.kt        # Hero banner, status, media openers & speed dial
    │   ├── ExtractorViewer.kt   # Syntax-highlighted HTML/JSON/MD/Text viewer
    │   ├── FileViewerScreen.kt  # Universal local/remote file viewer
    │   ├── MediaPlayers.kt      # Video, photo, audio & PDF viewers
    │   ├── TabsScreen.kt        # Multi-tab grid switcher
    │   ├── LibraryScreens.kt    # Bookmarks, history & saved extracts
    │   ├── NetworkInspectorScreen.kt
    │   └── SettingsScreen.kt
    └── theme/                   # Obsidian & arterial crimson M3 theme
```

---

## Build & Download APK

### Automated Build via GitHub Actions
This repository includes [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml), which automatically:
1. Runs unit tests (`:app:testDebugUnitTest`).
2. Builds `app-debug.apk` (`:app:assembleDebug`).
3. Uploads **`BloodBrowser-debug-apk`** as a downloadable artifact on every push, pull request, or manual **Run workflow** trigger.
4. *(Optional)* Builds a signed release APK when `KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` repository secrets are configured.
5. Publishes the APK to **GitHub Releases** whenever you push a version tag such as `v1.0.0`.

To download the APK from GitHub:
1. Open the **Actions** tab in your GitHub repository.
2. Select the latest **Build Android APK** workflow run.
3. Under **Artifacts**, download **`BloodBrowser-debug-apk`** and unzip `app-debug.apk`.

### Build Locally
Requirements: **JDK 21**, **Android SDK (API 37)**, and **Gradle 9.3.1**.

```bash
# 1. Create a local debug keystore (if not already present)
keytool -genkeypair -v -keystore debug.keystore \
  -storepass android -alias androiddebugkey -keypass android \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=Android Debug,O=Android,C=US"

# 2. Ensure .env exists
cp .env.example .env

# 3. Run unit tests and build the debug APK
gradle :app:testDebugUnitTest :app:assembleDebug
```

The output APK will be created at:
```text
app/build/outputs/apk/debug/app-debug.apk
```

---

## License & Attribution

Inspired by the design goals and output formats of [`context-dot-dev/blood-browser`](https://github.com/context-dot-dev/blood-browser).
