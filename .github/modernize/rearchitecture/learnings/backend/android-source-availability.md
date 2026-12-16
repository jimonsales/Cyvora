# Android Source Availability

An existing `android/` directory may contain only generated Gradle/Kotlin build folders, not the application source required for migration.

## What Happened

For Cyvora task `006-transform-android-supabase-call-sites`, `git ls-files android` returned no tracked files and `android/app/src` was absent. The directory existed, but its presence was not evidence that Android callsites or encrypted-session behavior could be inspected.

## Takeaway

Before attempting Android client changes, verify tracked source paths and `android/app/src`. Treat missing source as a blocker; do not infer endpoint shapes, callsites, or session compatibility from task descriptions or build-cache directories.

## History
- 2026-12-12 (Cyvora/006-transform-android-supabase-call-sites): initial
