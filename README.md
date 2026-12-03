# Event Tracker Android app

An offline Android app for recording events, searching entries, and exporting the currently displayed list to a PDF. Events are stored locally on the phone; no account, server, or internet connection is needed while using the app.

## Get an installable APK using a phone (cloud build)

This project includes a GitHub Actions workflow at `.github/workflows/android-build.yml`.

1. On your phone, sign in to GitHub or create a free account at https://github.com.
2. Create a **new repository**. A private repository is fine. Name it `event-tracker`.
3. Extract this ZIP on your phone. In the new GitHub repository, choose **Add file → Upload files** and upload the extracted project contents, including the hidden `.github` folder. Make sure `README.md`, `settings.gradle`, `build.gradle`, `gradle.properties`, `app/`, and `.github/` are at the repository's top level (not inside an extra enclosing folder).
4. Commit the upload to the `main` branch. GitHub Actions will start building automatically.
5. In the repository, open **Actions**, select **Build Android APK**, and wait for the run to finish with a green tick.
6. Open that completed run and download the artifact named **EventTracker-debug-apk**. It contains `app-debug.apk`.
7. Open the downloaded APK on your Android phone and follow Android's prompts to allow installation from that source if asked.

If the build fails, open the failed Actions run and share the error text or a screenshot; the workflow logs will show what needs fixing.

## Build locally (optional)

Open this project in Android Studio on a computer and run the `assembleDebug` Gradle task.

## App details

- Minimum Android version: Android 6.0 (API 23)
- Package: `com.example.eventtracker`
- Version: 1.0 (debug build)
- Events are stored in the app's local SQLite database.
- PDF export saves a PDF through Android's document picker. It exports the currently displayed list, including search-filtered results.

**Backup note:** PDF export is a readable record, not a restorable database backup. Keep the PDF somewhere safe. Uninstalling the app or clearing its storage can delete the locally stored events.
