# Daybook — native Android personal journal

Kotlin, native Android widgets, private atomic JSON file. No WebView, JavaScript, server, login or cloud database.

## Build
1. Install Android Studio with Android SDK 35 and JDK 17 (embedded JDK works if compatible).
2. Open this folder as a Gradle project. Allow Gradle sync and install missing SDK components. This source package does not include a Gradle wrapper; use Android Studio's Gradle configuration or install Gradle 8.9 and run `gradle wrapper --gradle-version 8.9` in the project root.
3. Open `app/src/main/java/com/daybook/personal/Coach.kt`, replace `PASTE_OPENAI_API_KEY_HERE` with your own API key, and change MODEL if needed. API billing is separate from ChatGPT subscriptions. Never share the resulting APK or commit a real key.
4. Build > Generate App Bundles or APKs > Generate APKs (or run `gradlew.bat assembleDebug` after creating wrapper). APK: `app/build/outputs/apk/debug/app-debug.apk`.
5. Transfer APK to Android phone (Android 8+) and allow installation from that source. Use the same signing key/application ID for future updates to retain data.

## Usage
Goals: add reasons, deadlines and habits. Today: write and save offline; drafts also save on navigation and pause. Generate AI summary sends the current goals and up to seven calendar days of saved entries (including previous daily coaching) to OpenAI. Progress: streak, weekly habit marks, mood/energy readings, on-demand weekly review. History: reopen entries. Goals also offers JSON backup export. Import is not implemented yet. Journal files are private to the app but not separately encrypted; uninstall or Clear storage removes them. Backups are unencrypted. No automatic cloud backup. API calls may cost money and send personal journal contents off device. No API key is included in the backup.

## Status
Source prototype only. Android SDK/Gradle were not available in the creation environment; compilation, APK installation and live API calls have not been tested. No actual APK is included. Charts are text readings in this first version; editing goals, backup restore, biometric lock, automatic weekly reminders and cloud sync are future improvements. The former browser data is not automatically migrated.
