# Gebeta Android (weekly submission build)

Native Android port of the Gebeta React prototype (`Natnael-Dev/Gebeta`, branch `main`).
Java and XML only. No backend and no database in this build: state is kept in SharedPreferences.

## Requirements
- Android SDK with platform 37 and build-tools 37.0.0 (Gradle downloads build-tools on the first build if missing).
- JDK 25, the toolchain pinned in `gradle/gradle-daemon-jvm.properties`. Gradle provisions it automatically via foojay if it is missing.
- Create `local.properties` in the project root (it is not included in the ZIP), for example:

      sdk.dir=C:/Users/<you>/AppData/Local/Android/Sdk

## Build and test
- Unit tests (24 domain and state tests): `./gradlew testDebugUnitTest`
- Debug APK: `./gradlew assembleDebug` (output: `app/build/outputs/apk/debug/app-debug.apk`)

On Windows PowerShell use `.\gradlew.bat` instead of `./gradlew`.

## Run on an emulator
Start an emulator (tested with Pixel 6, API 34), then install and launch:

    adb install -r app\build\outputs\apk\debug\app-debug.apk
    adb shell am start -n app.gebeta.delivery/.MainActivity

## Structure
- `app/src/main/java/app/gebeta/delivery/domain`: pricing, validation, orders, sanitising (ported from `src/domain`).
- `.../data`: catalog, restaurants, dishes, places (ported from `src/data.ts`).
- `.../state`: the store (ported from `src/store.ts`) and SharedPreferences persistence.
- `.../i18n`: localisation helpers. Strings: `app/src/main/res/values*/strings.xml` (6 languages).
- `.../nav`: navigator and screen factory. A screen id maps to `screens/<Id>Screen.java`.
- `.../screens`: one Fragment per React screen. Layouts: `res/layout/screen_*.xml`.

## Status
See `docs/PARITY_AND_TESTS.md` for what was run, the results, and the known differences from React.
Only the screens listed there were run on an emulator.
