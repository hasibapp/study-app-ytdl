# Study App YTDL (Study Tracker)

Android study-tracker app (package: `com.studytracker.hasib`) with YouTube/Web video playback, offline video download (yt-dlp engine), PDF study materials, notes, built-in Gemini AI browser, and Google Drive backup.

## Latest Release (v2.4.0)

| Field | Value |
|---|---|
| APK name | `Study_App_YTDL_v2.4.0.apk` |
| Version | `2.4.0` (versionCode `14`) |
| Package | `com.studytracker.hasib` |
| Min / Target SDK | 24 / 36 |
| ABI | `arm64-v8a` |
| Signing (SHA-1) | `3F:16:6F:5C:8B:8A:B4:9B:71:18:15:6E:E6:94:C1:DF:7A:7A:5C:E1` |
| Signing (SHA-256) | `F8:B9:E9:3C:42:B6:77:7F:6E:26:C8:84:66:B1:ED:52:90:A4:AC:9B:EA:08:DE:E8:46:6B:E8:B7:E8:E4:13:68` |
| Keystore | `debug.keystore` (alias `androiddebugkey`, same key as previous releases) |
| APK size | `61,895,841` bytes (≈ 59.03 MiB) |
| SHA-256 (APK) | `d366c59ed6cb754f5a99726189a6b9b53784d19732f76e2514f5bfdbba37c89a` |

### Download APK (v2.4.0)

```text
https://github.com/hasibapp/study-app-ytdl/releases/download/v2.4.0/Study_App_YTDL_v2.4.0.apk
```

- Release page: https://github.com/hasibapp/study-app-ytdl/releases/tag/v2.4.0
- Actions build: https://github.com/hasibapp/study-app-ytdl/actions
- Release-এ অতিরিক্ত ফাইল: `Study_App_YTDL_v2.4.0-source.zip`

## What's new in v2.4.0

- **Download প্যানেল (player পেজে inline + scrollable):** ভিডিও প্লেয়ারের Download বাটনে আর আলাদা popup/dialog খোলে না — প্লেয়ারের নিচে "ব্রাউজারে শিট দেখুন (আগের মতো)" বাটনের ঠিক নিচে ডাউনলোডার কার্ডটি inline দেখায় এবং পুরো পেজের সাথেই স্ক্রল হয়। ফরম্যাট চিপ ও বাটন কাটা যাওয়ার সমস্যা ঠিক করা হয়েছে (সাবজেক্ট পেজের ⋮ মেনু থেকে ডাউনলোড খুললে আগের মতো scrollable popup-ই থাকে)।
- **Fullscreen AI আইকন:** YouTube fullscreen প্লেয়ারে উপরে ডানদিকে স্পিকার / CC / সেটিংস আইকনের পাশে আগের **AI** আইকন (`ic_ai`) যোগ করা হয়েছে — চাপলে পাশের প্যানেলে AI (Gemini) খোলে।
- **AI Paste + Auto-send:** AI ব্রাউজারের উপরে 📋 Paste আইকনে ক্লিক করলে ক্লিপবোর্ডের টেক্সট Gemini-র চ্যাটবক্সে পেস্ট হয়ে **সাথে সাথেই send** হয়ে যায় (Send বাটন ক্লিক, না পেলে Enter)।
- **Back to classes (মিনি-প্লেয়ার নয়):** প্লেয়ারের "Back to classes" বাটনে চাপলে এখন মিনি-প্লেয়ার আসে না — প্লেয়ার বন্ধ হয়ে সরাসরি ক্লাস/সাবজেক্ট পেজে ফেরে। অন্য সব ক্ষেত্রে (সিস্টেম Back, swipe-down, minimize) আগের মতোই মিনি-প্লেয়ার আসে।
- আগের v2.3.0-এর Google Lens বাটন, Gemini paste, Smart Mapping paste ও লগইন সেশন সব বজায় আছে।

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
