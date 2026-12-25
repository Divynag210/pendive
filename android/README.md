# PhotoSync for Android

Copies the photos and videos taken between two dates to a pendrive. Built for Android 17,
runs on Android 8.0 and later.

[Privacy policy](privacy/PRIVACY.md) · [Publishing on Google Play](PLAY_STORE.md)

## Get the app

Open the latest **Android build** run under the repository's *Actions* tab:

- `PhotoSync-android-apk`: unzip and install `app-debug.apk` on your phone.
- `PhotoSync-android-release-unsigned`: the Play Store bundle, which you must sign first.

Each GitHub build of the APK is signed with a new debug key, so uninstall the previous
PhotoSync before installing one; otherwise the phone reports that the app was not installed.

## Use

1. Read the notice and tap **Agree and continue**.
2. Tap **Allow photo access** and choose to allow all, or only some photos.
3. Pick the dates, using a shortcut or by tapping the From and To tiles.
4. Plug in a pendrive (exFAT or FAT32), tap **Choose pendrive folder** and select it. If
   Android will not let you use the drive's top level, create a folder there and select that.
5. Tap **Sync**. Keep the app open until the tick appears.

Files go to `PhotoSync/yyyy-MM-dd/`. Syncing again copies only what is missing, and nothing is
deleted from the phone.

## Build

GitHub builds this after each Android change. To build on your own PC you need JDK 17 or
later and the Android SDK for API 37:

```powershell
cd android
.\gradlew.bat testDebugUnitTest lintRelease assembleDebug
```

## Limits

- Photos that exist only in cloud storage (removed from the phone) are not copied.
- FAT32 drives cannot hold files over 4 GB.
- Copying pauses or stops if the app is left in the background. Run it again to continue.
- Copies are not encrypted and keep the location saved in your photos.
