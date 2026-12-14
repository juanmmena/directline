# Directline

A native, local-first, offline-first Android application built with Kotlin and Jetpack Compose to start WhatsApp and WhatsApp Business conversations without saving phone numbers to Android Contacts.

## Screenshots

| Direct Chat | WhatsApp Business | Templates | Privacy & App Lock | Widget & History |
| :---: | :---: | :---: | :---: | :---: |
| ![Direct Chat](play-store-assets/en/01_direct_chat.png) | ![WhatsApp Business](play-store-assets/en/02_wa_business.png) | ![Templates](play-store-assets/en/03_templates.png) | ![Privacy and App Lock](play-store-assets/en/04_privacy_applock.png) | ![Widget and History](play-store-assets/en/05_widget_history.png) |

## Key Features

- **WhatsApp Click to Chat Launcher:** International phone validation & E.164 normalization (`libphonenumber`), country selector, optional prefilled message, and official `https://wa.me/...` launch via `ACTION_VIEW`.
- **Reusable Message Templates:** Categorized templates with dynamic variables (`{{name}}`, `{{phone}}`, `{{product}}`, `{{price}}`, `{{date}}`), live preview, and unresolved placeholder protection.
- **Interaction History:** Local log of WhatsApp launch attempts with phone number snapshots, quick reopen, and deletion.
- **Android Sharesheet Integration:** Share text or numbers from other apps into Directline for review before opening WhatsApp.
- **Google AdMob Integration:** Adaptive Banner and frequency-capped Interstitial ads using official Google test IDs in `debug` builds (configurable via `ADMOB_APP_ID`, `ADMOB_BANNER_AD_UNIT_ID`, and `ADMOB_INTERSTITIAL_AD_UNIT_ID` for `release` builds).
- **Privacy First:** Zero backend, zero accounts, no Android Contacts access, and automatic cloud backup disabled.

## Prerequisites

- **JDK 17+** (Gradle JVM toolchain configured to 17)
- **Android SDK** with:
  - Compile / Target SDK: **API 37**
  - Minimum SDK: **API 24** (Android 7.0+)
- **Android Studio** (recommended) or Android SDK Command-Line Tools (`adb`)

> Gradle (`9.1.0`) is bundled via `./gradlew`.

## Setup

1. **Configure the Android SDK path:**
   - Opening the project in **Android Studio** generates `local.properties` automatically.
   - For CLI builds, set `ANDROID_HOME` or create `local.properties`:
     ```properties
     sdk.dir=/path/to/your/Android/Sdk
     ```

## Building, Installing & Running

### Environments (Product Flavors)

Directline defines two product flavors under the `environment` dimension so `dev` and `prod` can be installed side by side on the same device:

| Flavor | Application ID | App Name | Launcher Icon | AdMob IDs |
| --- | --- | --- | --- | --- |
| `dev` | `com.juanmanuel.directline.dev` | `Directline Dev` | Includes `DEV` badge | Always Google test IDs |
| `prod` | `com.juanmanuel.directline` | `Directline` | Standard icon | Test IDs in `debug`; configured IDs in `release` |

### Command Line

```bash
# Run unit tests (both flavors)
./gradlew testDevDebugUnitTest testProdDebugUnitTest

# Build dev debug APK
./gradlew assembleDevDebug

# Install dev build on connected device / emulator
./gradlew installDevDebug

# Launch Directline Dev
adb shell am start -n com.juanmanuel.directline.dev/com.directline.MainActivity

# Build prod release APK
./gradlew assembleProdRelease

# Build prod release AAB for Google Play Store
# Output: app/build/outputs/bundle/prodRelease/app-prod-release.aab
./gradlew bundleProdRelease
```

> On Windows, replace `./gradlew` with `gradlew.bat`.

## Project Info

| Property | Value |
| --- | --- |
| Application ID (prod / dev) | `com.juanmanuel.directline` / `com.juanmanuel.directline.dev` |
| Namespace | `com.directline` |
| Min / Target / Compile SDK | 24 / 37 / 37 |
| Toolchain | JDK 17 / Kotlin 2.3.20 / KSP 2.3.6 |
| Android Gradle Plugin | 9.0.1 |
| Core Stack | Jetpack Compose, Material 3, Hilt, Room, DataStore, libphonenumber |
