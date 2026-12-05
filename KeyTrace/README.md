# KeyTrace for Android

This is a local typing-history utility. It records text entered in its own editor only; it does not monitor other apps, intercept system-wide keystrokes, or capture passwords.

## Build
The GitHub Actions workflow in the repository root builds this project. Open Actions, select "Build KeyTrace APK", run the workflow on branch keytrace-apk-build, then download the KeyTrace-debug-apk artifact from the completed run.

## Features
- Timestamped text snapshots from the in-app editor
- Local-only storage
- Search, pause/resume, TXT export and delete history
- No network permission or cloud service

Rapid edits are sampled; not every intermediate edit is guaranteed to be stored.
