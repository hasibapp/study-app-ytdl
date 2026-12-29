# Study App YTDL (Study Tracker)

Android study-tracker app (package: `com.studytracker.hasib`) with YouTube/Web video playback, offline video download (yt-dlp engine), PDF study materials, notes, built-in Gemini AI browser, and Google Drive backup.

## Latest Release (v2.3.0)

| Field | Value |
|---|---|
| APK name | `Study_App_YTDL_v2.3.0.apk` |
| Version | `2.3.0` (versionCode `13`) |
| Package | `com.studytracker.hasib` |
| Min / Target SDK | 24 / 36 |
| ABI | `arm64-v8a` |
| Signing (SHA-1) | `3F:16:6F:5C:8B:8A:B4:9B:71:18:15:6E:E6:94:C1:DF:7A:7A:5C:E1` |
| Signing (SHA-256) | `F8:B9:E9:3C:42:B6:77:7F:6E:26:C8:84:66:B1:ED:52:90:A4:AC:9B:EA:08:DE:E8:46:6B:E8:B7:E8:E4:13:68` |
| Keystore | `debug.keystore` (alias `androiddebugkey`, same key as previous releases) |
| APK size | `61,893,337` bytes (≈ 59.03 MiB) |
| SHA-256 (APK) | `e956077b60f8828f909a69030248ec88b15683b90958fcba071245c4c3115b65` |

### Download APK (v2.3.0)

```text
https://github.com/hasibapp/study-app-ytdl/releases/download/v2.3.0/Study_App_YTDL_v2.3.0.apk
```

- Release page: https://github.com/hasibapp/study-app-ytdl/releases/tag/v2.3.0
- Actions build: https://github.com/hasibapp/study-app-ytdl/actions
- Release-এ অতিরিক্ত ফাইল: `Study_App_YTDL_v2.3.0-source.zip`, ঠিক করা সম্পূর্ণ সোর্স `Study_App_YTDL_v17_12-29.zip` এবং মূল আপলোডকৃত `Study_App_YTDL_v15_12-29.zip`

## What's new in v2.3.0

- **Player Lens button:** ভিডিও প্লেয়ারের নিচে ডান দিকে আগের ৪টি আইকনের (camera, note, settings, fullscreen) সাথে ৫নং **Google Lens** আইকন যোগ করা হয়েছে — ক্লিক করলে কন্ট্রোল লুকিয়ে বর্তমান ভিডিও ফ্রেম ক্যাপচার হয়ে Google Lens-এ যায় (pdf-gallery-র Lens লঞ্চার পোর্ট করা)।
- **AI Browser top-bar Paste:** Gemini ব্রাউজারের উপরে 🔒 আইকনের পাশে 📋 Paste আইকন — ক্লিক করলে মোবাইলের ক্লিপবোর্ডে থাকা সর্বশেষ কপি করা টেক্সট সরাসরি Gemini-র চ্যাটবক্সে auto-paste হয়।
- **Smart Mapping Paste:** Smart Mapping ডায়ালগে `copy` বাটনের পাশে `paste` বাটন — ক্লিপবোর্ডের লিংক/টেক্সট এক ক্লিকে বসে (বাটনগুলো ছোট স্ক্রিনে auto-wrap হয়)।
- আগের v2.2.0-এর Gemini লগইন সেশন, Chrome UA, কুকি ফ্লাশ সব বজায় আছে।

- **AI Browser (Gemini) fix:** `https://gemini.google.com/app` opens inside the app's built-in browser like image 01 (top bar: 🔒 `gemini.google.com` + reload; bottom nav AI tab / video-player side panel).
- **Gemini login persistence:** Once logged in, the session is remembered across app restarts (persistent cookies + third-party cookies + DOM storage/database, `CookieManager.flush()` on page finish and app pause).
- **Google sign-in compatibility:** WebView User-Agent is converted from the default WebView UA (removing `; wv` / `Version/4.0`) to a standard Chrome Mobile UA so Google does not block sign-in inside the WebView.
- **Better WebView handling:** Keyboard inset padding (`imePadding`), in-WebView back navigation before closing the AI tab, external non-http(s) links routed to system apps, progress bar and error message.

## Main Features (code-based)

- **Built-in AI Browser panel (Gemini):** In-app WebView opening `https://gemini.google.com/app` with persistent login session; usable as the bottom-nav AI tab or side panel beside the video player (`AiBrowser.kt`).
- **Subject / Chapter / Lecture organizer:** Study content structured as Subjects → Papers/Chapters → Lectures (`Subject`, `Paper`, `Chapter`, `Lecture` in `model/StudyModels.kt`).
- **Home & subject browsing UI:** Home screen, subject detail screen, and analytics screens (`ui/screens/*`).
- **Built-in video player:** In-app lecture playback with custom controls/overlay, mini-player overlay, and next/previous navigation (`VideoPlayerView.kt`, `ExoPlayerView.kt`, `PlayerControlsOverlay.kt`, `MiniPlayerOverlay.kt`).
- **YouTube playback support:** YouTube player view and control bar integration for YouTube links (`YouTubePlayerView.kt`, `YouTubeButtonBar.kt`).
- **Share-to-app import:** Accepts `ACTION_SEND` (`text/plain`) so links shared from YouTube, Facebook, Instagram, Telegram, etc. open directly in the app (`AndroidManifest.xml`).
- **Offline video download (yt-dlp):** Bundled `youtubedl-android` + FFmpeg engine for downloading videos; background foreground-service with notifications (`YtDlpEngine.kt`, `VideoDownloadService.kt`, `VideoDownloader.kt`, `DownloadTracker.kt`).
- **Downloads manager:** Downloads screen, download dialog/progress tracking, delete single/all downloaded videos, local-path mapping (`DownloadsScreen.kt`, `DownloadDialog.kt`).
- **PDF support:** Open/download study PDFs, in-app native PDF rendering, PDF download foreground service (`PdfDownloader.kt`, `PdfDownloadService.kt`, `NativePdfRendererView.kt`).
- **Video notes:** Per-lecture notes panel saved in app data (`VideoNotesPanel.kt`, `StudyViewModel.saveVideoNote`).
- **Favorites / Completed / Recent:** Mark lectures favorite or completed, recent videos list with quick resume (`RecentDialog.kt`, `RecentStore.kt`, toggles in `StudyViewModel`).
- **Search & filters:** Lecture search and filtering (`StudyViewModel` filter state, screens/components).
- **Backup & restore:** Local backup flow plus Google Drive backup integration (`BackupDialog.kt`, `GoogleDriveBackupCard.kt`, `GoogleDriveBackup.kt`).
- **Smart mapping & admin tools:** Smart mapping and password-protected admin actions (`SmartMappingDialog.kt`, `AdminPasswordDialog.kt`).
- **Utilities & Theming:** In-app calculator panel, Material 3 Compose UI, dark/light/system theme modes, Bangla font (`kalpurush.ttf`).

## Build (GitHub Actions)

Workflow: `.github/workflows/build-apk.yml`

- Trigger: push to `main`/`master`, tag `v*`, or manual `workflow_dispatch`.
- Builds debug APK with Gradle 9.3.1 + JDK 21 on `ubuntu-latest`.
- Verifies signing cert SHA-1 with `apksigner verify --print-certs` against both the project keystore and the previous release APK before creating a release.
- Uploads APK as a workflow artifact, and on `v*` tags publishes APK + source ZIP to GitHub Release (`softprops/action-gh-release`).

## Local / Termux build

See [`TERMUX_BUILD.md`](TERMUX_BUILD.md) for Termux build instructions. The repo also includes `build_termux.sh` and `debug.keystore` (same signing key used by CI).
