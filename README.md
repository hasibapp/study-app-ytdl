# Study App YTDL (Study Tracker)

Android study-tracker app (package: `com.studytracker.hasib`) with YouTube/Web video playback, offline video download (yt-dlp engine), PDF study materials, notes, and Google Drive backup.

## Latest Release (v2.0.0)

| Field | Value |
|---|---|
| APK name | `Study_App_YTDL_v2.0.0.apk` |
| Version | `2.0.0` (versionCode `10`) |
| Package | `com.studytracker.hasib` |
| Min / Target SDK | 24 / 36 |
| ABI | `arm64-v8a` |
| Signing (SHA-1) | `3F:16:6F:5C:8B:8A:B4:9B:71:18:15:6E:E6:94:C1:DF:7A:7A:5C:E1` |
| Signing (SHA-256) | `F8:B9:E9:3C:42:B6:77:7F:6E:26:C8:84:66:B1:ED:52:90:A4:AC:9B:EA:08:DE:E8:46:6B:E8:B7:E8:E4:13:68` |
| APK size | `61,855,923` bytes (≈ 59.0 MiB) |
| SHA-256 (APK) | `e4d77a959a1d2202a7c5dd3e04816fcf9d78b69aabdaf280b44984077f5e758b` |
| Keystore | `debug.keystore` (alias `androiddebugkey`, same key as v1.7) |

### Download APK (v2.0.0)

```text
https://github.com/hasibapp/study-app-ytdl/releases/download/v2.0.0/Study_App_YTDL_v2.0.0.apk
```

- Release page: https://github.com/hasibapp/study-app-ytdl/releases/tag/v2.0.0
- Actions build: https://github.com/hasibapp/study-app-ytdl/actions

> Release-এ আছে: `Study_App_YTDL_v2.0.0.apk` (58.99 MiB / 61,855,923 bytes), `Study_App_YTDL_v2.0.0-source.zip` এবং GitHub-এর স্বয়ংক্রিয় Source code ZIP।

## Main Features (code-based)

- **Subject / Chapter / Lecture organizer:** Study content is structured as Subjects → Papers/Chapters → Lectures (model: `Subject`, `Paper`, `Chapter`, `Lecture` in `model/StudyModels.kt`).
- **Home & subject browsing UI:** Home screen, subject detail screen, analytics/details screens (`ui/screens/*`).
- **Built-in video player:** In-app lecture playback with player controls/overlay, mini-player overlay, and next/previous lecture navigation (`VideoPlayerView`, `ExoPlayerView`, `PlayerControlsOverlay`, `MiniPlayerOverlay`, `StudyViewModel` playback state).
- **YouTube playback support:** YouTube player view + button bar integration for YouTube links (`YouTubePlayerView.kt`, `YouTubeButtonBar.kt`).
- **Share-to-app import:** Accepts `ACTION_SEND` (`text/plain`) so YouTube/Facebook/Instagram/Telegram/shared links can be sent into the app (`AndroidManifest.xml`, `MainActivity`/ViewModel shared-text handling).
- **Offline video download (yt-dlp):** Download videos for offline use via bundled `youtubedl-android` + FFmpeg engine; background download service + notifications + foreground data-sync service (`YtDlpEngine.kt`, `VideoDownloadService.kt`, `VideoDownloader.kt`, `DownloadTracker.kt`).
- **Downloads manager:** Downloads screen, download dialog/progress tracking, delete single/all downloaded videos, and local-path mapping for downloaded lectures (`DownloadsScreen.kt`, `DownloadDialog.kt`, `StudyViewModel` download methods).
- **PDF support:** Open/download study PDFs, in-app/native PDF rendering, PDF download foreground service (`PdfDownloader.kt`, `PdfDownloadService.kt`, `NativePdfRendererView.kt`).
- **Video notes:** Per-lecture rich/video notes panel saved in app data (`VideoNotesPanel.kt`, `StudyViewModel.saveVideoNote`).
- **Favorites / Completed / Recent:** Mark lectures favorite or completed, keep recent played videos, quick resume (`RecentDialog.kt`, `RecentStore.kt`, favorite/completed toggles in `StudyViewModel`).
- **Search & filters:** Lecture search/filter support in study lists (`StudyViewModel` search/filter state, UI screens/components).
- **Backup & restore:** Local backup flow plus Google Drive backup integration (Google Sign-In / Drive file scope) (`BackupDialog.kt`, `GoogleDriveBackupCard.kt`, `GoogleDriveBackup.kt`).
- **Smart mapping / admin tools:** Smart mapping dialog and admin-password-gated admin actions (`SmartMappingDialog.kt`, `AdminPasswordDialog.kt`, admin state in `StudyViewModel`).
- **Calculator & utilities:** In-app calculator panel and general utility helpers (`CalculatorPanel.kt`, `util/*`).
- **Theming / UI:** Jetpack Compose Material 3 UI, dark/light/system theme mode, custom Bangla font assets (`kalpurush.ttf`), app icons.

## Build (GitHub Actions)

Workflow: `.github/workflows/build-apk.yml`

- Trigger: push to `main/master`, tag `v*`, or manual `workflow_dispatch`.
- Builds debug APK with Gradle 9.3.1 + JDK 21 on `ubuntu-latest`.
- Verifies signing cert SHA-1 matches the expected project keystore and also matches the previous release APK (`v1.7`) before publishing.
- Uploads APK as workflow artifact.
- On `v*` tag, publishes APK + source ZIP to GitHub Release (`softprops/action-gh-release`).

## Local / Termux build

See [`TERMUX_BUILD.md`](TERMUX_BUILD.md) for Termux build instructions. The repo also includes `build_termux.sh` and `debug.keystore` (same signing key used by CI).
