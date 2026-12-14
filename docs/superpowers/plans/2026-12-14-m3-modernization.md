# Selkie M3 Modernization Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: superpowers:executing-plans. Steps use checkbox syntax.

**Goal:** YouTube works again, Material 3 Expressive on the main flow, fork renamed Selkie.

**Architecture:** Dependency and toolchain bumps first, then theme, then two screens, then identity. No new modules.

**Tech Stack:** Kotlin, Jetpack Compose, Material3 1.5.0, youtubedl-android 0.18.1.

**Spec:** docs/superpowers/specs/2026-12-14-m3-modernization-design.md

## Global Constraints
- minSdk 24, targetSdk 35, compileSdk 37, AGP 9.1+, Kotlin 2.2.20+, Compose BOM 2026.12.00.
- Keep ABI splits, MMKV 1.3.x, `color` module, dynamic color, high-contrast black, translations.
- New strings in English only. Branch `modernize-m3`, no push.
- Every gradle run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17 ~/.claude/bin/gg-test-lock.sh claude ./gradlew <task>`.
- M3 values come from ../m3-skill references; others labelled as our decision.

## Review Focus
- Old Android (24-30): expressive theme and shapes render without crash.
- Large font scale: download sheet and main screen stay usable.
- Long titles and many queued items: cards truncate, list scrolls.
- Share-to-app flow (QuickDownloadActivity) shows the same new sheet.
- Renamed app ID: file provider, notification actions and cancel still work.

## Tasks
Each task ends with `:app:assembleDebug :app:testDebugUnitTest` passing, then a commit.

### Task 0: Baseline
- [ ] Create branch, commit spec and plan, run the check on untouched code.

### Task 1: Engine
**Files:** gradle/libs.versions.toml
- [ ] `youtubedlAndroid = "0.18.1"`; check; commit `fix: update youtubedl-android to 0.18.1 (bundles QuickJS)`.

### Task 2: Toolchain
**Files:** gradle/libs.versions.toml, gradle/wrapper/gradle-wrapper.properties, build.gradle.kts, app/build.gradle.kts, color/build.gradle.kts, gradle.properties
- [ ] Follow android-skills:agp-9-upgrade. Apply Global Constraints versions. Fix compile errors only, no UI change.
- [ ] Check; commit `build: AGP 9, Kotlin 2.2, compileSdk 37, stable Compose BOM`.

### Task 3: Theme
**Files:** app/src/main/java/com/junkfood/seal/ui/theme/{Theme,Type,Shape}.kt
- [ ] `SealTheme` signature unchanged; body uses `MaterialExpressiveTheme(colorScheme, motionScheme = MotionScheme.expressive(), shapes, typography)` with emphasized styles.
- [ ] Check; commit `feat(ui): Material 3 Expressive theme`.

### Task 4: Main screen
**Files:** ui/page/downloadv2/DownloadPageV2.kt, VideoCardV2.kt
- [ ] Read skill refs fabs.md, feedback.md, containment.md. One hero action, `LinearWavyProgressIndicator`/`CircularWavyProgressIndicator` for active items, active and finished separated by containment.
- [ ] Check; screenshots light/dark/high contrast and font scale 1.5; commit `feat(ui): expressive download screen`.

### Task 5: Download sheet
**Files:** ui/page/downloadv2/configure/DownloadDialogV2.kt, FormatPage.kt
- [ ] Read buttons.md, feedback.md. Connected button groups for audio/video, emphasized selected format, `LoadingIndicator` while fetching.
- [ ] Check; screenshots, also via share intent; commit `feat(ui): expressive download sheet`.

### Task 6: Identity
**Files:** app/build.gradle.kts, res/values/strings.xml, launcher icon resources, NotificationActionReceiver.kt, util/UpdateUtil.kt, ui/page/settings/about/AboutPage.kt, TroubleshootingPage.kt, README.md
- [ ] applicationId `com.hencydsouza.selkie`; names Selkie / Selkie Debug / Selkie Preview; brand strings in all locales.
- [ ] Updater and repo/issue links to hencydsouza24/Seal; "based on Seal by JunkFood02"; keep license and sponsor links.
- [ ] Icon: new background colour and M3 shape behind the same mark.
- [ ] Check; commit `feat: rename fork to Selkie`.

### Task 7: Live verification
- [ ] Emulator: real YouTube download, cancel from notification, open file, install beside official package id.
- [ ] Fresh reviewer over the branch diff.
