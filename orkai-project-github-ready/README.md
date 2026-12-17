# GymClass Mod Menu — Android build starter

This repository is configured to build a **debug APK** with GitHub Actions.

## Build on GitHub

1. Create a new GitHub repository.
2. Upload the contents of this ZIP (upload the files inside the folder, not the ZIP itself).
3. Make sure the default branch is named `main`.
4. Open **Actions** → **Build Android APK**.
5. Select **Run workflow** (or push a commit to `main`).
6. Open the completed workflow run and download the `gymclass-mod-menu-debug-apk` artifact.

## Important limitations

- The APK currently builds a standalone WebView menu demonstration.
- The menu switches are visual UI toggles only. They do **not** modify Gym Class VR or connect to its game state.
- The included GameGuardian Lua files are separate, unverified scripts and are not compiled into the APK.
- The original `file10.java` was not wired into the Android app: its package and runtime assumptions do not match this project. It is retained in `reference/` for inspection, not built.
- A successful APK build does not mean the overlay works inside a VR game. Test only on a device and software you are authorized to modify.

## Requirements

- Android Gradle Plugin 8.3.2
- Gradle 8.6
- Java 17
