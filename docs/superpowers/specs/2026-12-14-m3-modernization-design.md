# Selkie (fork of Seal): fix downloads, rename, refresh to Material 3 Expressive

## Intent
Make the app download from YouTube again, then make the main flow look and move like a current Android app.
Upstream app code has not changed since April 2025.

## Goals
1. YouTube downloads work (upstream #2305, #2502, #2620, #2640).
2. Build tools and libraries current enough for stable Material 3 Expressive.
3. Expressive theme applied app-wide: motion scheme, emphasized type, shapes.
4. Main download screen and download sheet redesigned following the m3-expressive skill.
5. Own identity: name Selkie, own app ID, slightly changed icon, credit to Seal.

## Non-goals
Redesigning settings or other screens, new tablet/foldable layouts, new features, triaging the other open issues,
raising targetSdk (stays 35) or minSdk (stays 24), replacing the color system (the `color` module stays).

## Anti-goals
Lost dynamic color, dark or high-contrast black theme,
translations or 32-bit support. Decoration that does not guide attention.

## Approaches
- **A. Theme only.** Smallest, least visible.
- **B. Fix + M3 refresh (picked).** Fixes the main breakage and changes what users see most. Settings inherit the theme.
- **C. Full redesign.** Every screen. Much larger diff, harder to keep in step with upstream.

## How
Each step is its own commit on branch `modernize-m3` and must build before the next.

1. **Engine:** `youtubedlAndroid` 0.17.3 -> 0.18.1. It adds QuickJS and passes it to yt-dlp itself; no app code change expected.
2. **Toolchain:** Material3 1.5.0 requires compileSdk 37, AGP 9.1+ and Kotlin 2.2.20+. Move AGP, Gradle, Kotlin, KSP, Room,
   Compose BOM (alpha BOM -> stable 2026.12.00) and whatever else those force. Use the `agp-9-upgrade` skill. No UI change.
3. **Theme:** `SealTheme` uses `MaterialExpressiveTheme` with `MotionScheme.expressive()`; emphasized typography; M3 shape scale.
4. **Main screen** (`DownloadPageV2`, `VideoCardV2`): one hero action (start a download); wavy progress on active items;
   containment and shape to separate active from finished.
5. **Download sheet** (`DownloadDialogV2`, `FormatPage`): connected button groups for choices such as audio/video,
   emphasized selected format, loading indicator while fetching info.
6. **Identity:** `app_name` and visible "Seal" brand text become "Selkie" (debug/preview too). `applicationId` becomes
   `com.hencydsouza.selkie`; code namespace stays `com.junkfood.seal` to keep the diff small. Check hardcoded package
   prefixes (`NotificationActionReceiver`). Icon: same mark, new background color and an M3 shape behind it.
   Updater (`UpdateUtil`) and repo/issue links point to `hencydsouza24/Seal`, so the app never offers upstream APKs.
   README and About say "based on Seal by JunkFood02"; license, copyright and author sponsor links stay.
   Reason: upstream README forbids forks from using the name. App installs beside official Seal; no data carries over.

Every value and component choice comes from the skill's references; anything not in M3 is labelled as our decision.

## Constraints
minSdk 24, ABI splits, MMKV 1.3.x (32-bit), existing ktfmt style, GPL-3.0, existing string resources (new strings in English only).

## Verification
- Each step: debug build and existing unit tests.
- Steps 1 and 5: real YouTube download on a device or emulator (live, not mocked). Selkie installs beside official Seal.
- Steps 3-5: screenshots in light, dark and high contrast.

## Left to the builder
Exact library versions for step 2, spacing and per-component details within the skill's references.

## As built (changes from the plan)
- compileSdk is 37.1, not 37 (Compose 1.13 requires it).
- Format fetch uses a wavy circular indicator, not the loading indicator (that one is for waits under 5 s).
- Added: MMKV 1.3.17 and AppCompat 1.8.0 (both fixed launch crashes), Download/Selkie folder.
- Known limit: on 16 KB page devices the bundled ffmpeg (youtubedl-android 0.18.1) cannot load, so merging and post-processing fail.
- Android 7.x still shows the old launcher icon (PNG mipmaps unchanged).
