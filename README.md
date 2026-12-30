# Study App YTDL (Study Tracker)

Android study-tracker app (package: `com.studytracker.hasib`) with YouTube/Web video playback, offline video download (yt-dlp engine), PDF study materials & T:P PDF annotations, video notes, built-in Gemini AI browser, and Google Drive backup.

## Latest Release (v2.5.0)

| Field | Value |
|---|---|
| APK name | `Study_App_YTDL_v2.5.0.apk` |
| Version | `2.5.0` (versionCode `15`) |
| Package | `com.studytracker.hasib` |
| Min / Target SDK | 24 / 36 |
| ABI | `arm64-v8a` |
| Signing (SHA-1) | `3F:16:6F:5C:8B:8A:B4:9B:71:18:15:6E:E6:94:C1:DF:7A:7A:5C:E1` |
| Signing (SHA-256) | `F8:B9:E9:3C:42:B6:77:7F:6E:26:C8:84:66:B1:ED:52:90:A4:AC:9B:EA:08:DE:E8:46:6B:E8:B7:E8:E4:13:68` |
| Keystore | `debug.keystore` (alias `androiddebugkey`, same key as previous releases) |
| APK size | `61,961,281` bytes (`59.09` MiB) |
| SHA-256 (APK) | `06c4d50b4b85803399d6122ee7a5e45d9a8882422a1a5f26ee6ff294df7e128f` |

### Download APK (v2.5.0)

```text
https://github.com/hasibapp/study-app-ytdl/releases/download/v2.5.0/Study_App_YTDL_v2.5.0.apk
```

- Release page: https://github.com/hasibapp/study-app-ytdl/releases/tag/v2.5.0
- Actions build: https://github.com/hasibapp/study-app-ytdl/actions
- Release-এ অতিরিক্ত ফাইল: `Study_App_YTDL_v2.5.0-source.zip`

## What's new in v2.5.0

- **Smart Link Mapping T:P:** প্রতিটি ক্লাসের জন্য T:P PDF লিঙ্ক আলাদাভাবে ম্যাপ করা যায়; সব ক্লাসে একই PDF হলে এক ক্লিকে `same all`; কোনো ক্লাসে PDF না থাকলে `N/A`।
- **T:P PDF প্যানেল:** প্লেয়ারের পাশের প্যানেলে ক্লাস স্লাইডের বদলে ঐ ক্লাসের T:P PDF খুলে; প্লেয়ারে `Class 03` ধাঁচে ক্লাস নম্বর শিরোনাম।
- **Fullscreen T:P PDF আইকন:** YouTube fullscreen প্লেয়ারে উপরে ডানদিকে T:P PDF আইকন — চাপলে পাশের প্যানেলে ঐ ক্লাসের T:P PDF খোলে।
- **PDF-এ আঁকা ও সেভ:** ডাউনলোড করা T:P PDF-এর উপর পেন/ইরেজার দিয়ে লিখে/দাগিয়ে সেভ করা যায় (মাল্টি-পেজ সাপোর্ট)।
- **PDF Fullscreen ও Save to File:** PDF ফুল স্ক্রিনে দেখা (জুম ও রোটেট) এবং ফোনের যেকোনো ফোল্ডারে `save to File` দিয়ে সেভ।
- **Smart Mapping-এ N/A ও ক্রম ঠিক:** ভিডিও লিঙ্ক ম্যাপিংয়ে `N/A` (ক্লাসে ভিডিও নেই) রাখা যায়; কম লিঙ্ক দিলেও লেকচার মোছে না বা লিঙ্ক সরে না।
- **Bug fixes:** আলাদা অধ্যায়ের লেকচারে ভুল class slide দেখানোর সমস্যা ঠিক; ভুল অধ্যায়ে সম্পন্ন/favorite/edit হওয়া ঠিক; ভিডিও নোট backup/restore ও Recent ভিডিওর নোট সংরক্ষণ ঠিক করা হয়েছে (নোট লেখার সময় অন্য ক্লাসে গেলেও নোট ঠিক লেকচারে সেভ হয়)।
- আগের সব ফিচার (Lens বাটন, inline Download প্যানেল, Gemini paste + auto-send, fullscreen AI আইকন, mini-player ইত্যাদি) অপরিবর্তিত আছে।

## Main Features (code-based)

- **Subject / Chapter / Lecture organizer:** Study content structured as Subjects → Papers/Chapters → Lectures; class data stored in a local JSON backup (`model/StudyModels.kt`, `data/StudyRepository.kt`).
- **Home, subject & analytics screens:** Home screen, subject detail, detailed analytics and analytics details screens (`ui/screens/*`).
- **Built-in video player:** In-app lecture playback with custom controls overlay, mini-player overlay, next/previous lecture navigation (`VideoPlayerView.kt`, `ExoPlayerView.kt`, `PlayerControlsOverlay.kt`, `MiniPlayerOverlay.kt`).
- **YouTube playback support:** YouTube player view + fullscreen control bar; fullscreen AI, T:P PDF and Lens icons (`YouTubePlayerView.kt`, `YouTubeButtonBar.kt`).
- **Class slides & T:P PDF panel:** Side panel to view each lecture's class slide PDF or T:P PDF, with full screen, zoom, rotate and save-to-file (`VideoPlayerView.kt`, `PdfExtras.kt`, `NativePdfRendererView.kt`).
- **PDF annotations:** Draw with pen/eraser on downloaded T:P PDF and save the annotated PDF (`PdfExtras.kt` — `PdfDrawDialog`, `saveDrawnPdf`).
- **Built-in Gemini AI browser:** In-app WebView opening `https://gemini.google.com/app` with persistent login session (Chrome Mobile UA, cookies, DOM storage), top-bar clipboard **Paste** with auto-send, and AI panel beside the player (`AiBrowser.kt`, `AiPanel`).
- **Google Lens:** Captures the current player frame and sends it to Google Lens from player controls and YouTube fullscreen (`GoogleLensHelper.kt`, `ic_google_lens.xml`, `file_paths.xml`).
- **Share-to-app import:** Accepts `ACTION_SEND` (`text/plain`) from YouTube, Facebook, Instagram, Telegram, etc. and opens links directly in the app (`AndroidManifest.xml`).
- **Offline video download (yt-dlp):** Bundled `youtubedl-android` + FFmpeg engine, background foreground-service with notifications (`YtDlpEngine.kt`, `VideoDownloadService.kt`, `VideoDownloader.kt`, `DownloadTracker.kt`).
- **Downloads manager:** Downloads screen, inline download panel on the player page, progress tracking, delete single/all downloaded videos (`DownloadsScreen.kt`, `DownloadDialog.kt`).
- **PDF support:** Download study PDFs in background, render PDFs natively in-app (`PdfDownloader.kt`, `PdfDownloadService.kt`, `NativePdfRendererView.kt`).
- **Video notes:** Per-lecture notes panel with auto-save, kept for shared/recent videos too, included in backup/restore (`VideoNotesPanel.kt`, `RecentStore.kt`).
- **Favorites / Completed / Recent:** Mark lectures favorite or completed, recent videos list with quick resume (`RecentDialog.kt`, `RecentStore.kt`).
- **Search & filters:** Lecture search and filtering (`StudyViewModel` filter state, screens/components).
- **Smart link mapping:** Map multiple YouTube/sheet links at once, `same all`, N/A support, and separate **Smart Link Mapping T:P** for T:P PDF links (`SmartMappingDialog.kt`, `SubjectDetailScreen.kt`).
- **Backup & restore:** Local backup flow plus Google Drive backup integration (`BackupDialog.kt`, `GoogleDriveBackupCard.kt`, `GoogleDriveBackup.kt`).
- **Admin tools:** Password-protected admin actions for destructive edits (`AdminPasswordDialog.kt`).
- **Utilities & theming:** In-app calculator panel, Material 3 Compose UI, dark/light/system theme modes, Bangla font (`CalculatorPanel.kt`, `ui/theme/*`).

## Build (GitHub Actions)

Workflow: [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml)

- Trigger: push to `main`/`master`, tag `v*`, or manual `workflow_dispatch`.
- `permissions: contents: write`.
- Builds debug APK with Gradle 9.3.1 + JDK 21 on `ubuntu-latest` (Android platform `android-36.1`, build-tools `36.0.0`).
- Verifies the APK signing certificate with `apksigner verify --print-certs`:
  - matches the expected keystore SHA-1 (`debug.keystore`, alias `androiddebugkey`), and
  - matches the previous release APK (`v2.4.0`) SHA-1.
- If either SHA-1 does not match, the job **fails** and no release is created.
- Uploads APK + source ZIP as workflow artifacts, and on `v*` tags publishes them to GitHub Release (`softprops/action-gh-release@v2`).

## Local / Termux build

See [`TERMUX_BUILD.md`](TERMUX_BUILD.md) for Termux build instructions. The repo also includes [`build_termux.sh`](build_termux.sh) and `debug.keystore` (the same signing key used by CI).
