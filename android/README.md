# PhotoSync for Android

Copies the photos and videos taken between two dates to a pendrive.

## Install

1. Build the APK (below) and send `app-debug.apk` to the phone.
2. Open it on the phone and allow installing from that source.
3. Plug in a pendrive with a USB-C (or OTG adapter) connection, formatted exFAT or FAT32.

Needs Android 8.0 or later.

## Use

1. Tap **Allow photo access** and choose **Allow all**.
2. Pick the dates, using a shortcut or by tapping the From and To tiles.
3. Tap **Choose pendrive folder** and select the drive. If Android will not let you use the
   drive's top level, create a folder there and select that.
4. Tap **Sync**. Keep the app open until the tick appears.

Files go to `PhotoSync/yyyy-MM-dd/`. Syncing again copies only what is missing, and nothing is
deleted from the phone.

## Build on GitHub

The **Android build** workflow tests the app and builds the APK after each Android change.
Download `PhotoSync-android-apk` under *Artifacts* on the run's page and unzip it.

Each GitHub build is signed with a new debug key, so uninstall the previous PhotoSync before
installing one; otherwise the phone reports that the app was not installed.

## Build on your PC

Needs JDK 11 and the Android SDK (platform 32).

```powershell
cd android
.\gradlew.bat testDebugUnitTest assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. It is signed with a debug
key: fine for your own phone, not for the Play Store, which also requires a newer target SDK.

## Limits

- Photos that exist only in cloud storage (removed from the phone) are not copied.
- FAT32 drives cannot hold files over 4 GB.
- Copying pauses or stops if the app is left in the background. Run it again to continue.
