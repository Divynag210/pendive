# PhotoSync

Copies the photos and videos taken between two dates to a pendrive, on iPhone and iPad.

[Privacy policy](ios-privacy/PRIVACY.md) · [Publishing on the App Store](APP_STORE.md) ·
[Android version](android/README.md)

## What it does

- Pick dates with one tap (Today, Last 7 days, This month, Last month) or on a calendar.
- Previews show the time and day each photo or video was taken.
- Pick a folder on the pendrive once; the app remembers it.
- Files are copied to `PhotoSync/yyyy-MM-dd/` on the drive.
- Syncing again only copies what is missing. Nothing is deleted from the device or the drive.
- Originals are kept, including the video part of Live Photos and RAW files. Edited photos get
  an extra `_edited` copy.
- Photos stored only in iCloud are downloaded first (this uses your data or Wi-Fi).

## What you need

- iPhone or iPad on iOS / iPadOS 16 or later.
- A pendrive that fits the device: USB-C on newer iPhones and iPads; a Lightning drive or a
  Lightning to USB 3 Camera Adapter for older ones.
- Drive formatted as **exFAT** (recommended), FAT32, APFS or Mac OS Extended. NTFS will not
  work. FAT32 cannot hold files over 4 GB.

## Get the app

The **iOS build** workflow runs under the repository's *Actions* tab. Each successful run has:

- `PhotoSync-unsigned-ipa`: the app, not yet signed.
- `PhotoSync-screenshots`: pictures from the automatic check on an iPhone and an iPad.

### Install from Windows

1. Download `PhotoSync-unsigned-ipa` and unzip it.
2. Sign and install the `.ipa` with a sideloading tool such as Sideloadly or AltStore. These
   third-party tools ask for your Apple ID, so consider using a separate one.
3. On the device, turn on *Settings > Privacy & Security > Developer Mode*.

With a free Apple ID the app stops opening after 7 days and has to be installed again.
A paid Apple Developer account lasts a year.

### Build on a Mac

```sh
brew install xcodegen
xcodegen generate
open PhotoSync.xcodeproj
```

In Xcode choose your Team under *Signing & Capabilities*, connect the device and press Run.

## Use

1. Read the welcome screen and tap **Continue**.
2. Tap **Allow photo access** and share all photos, or only some.
3. Plug in the pendrive, tap **Choose pendrive folder**, then Browse, your drive, Open.
4. Set the dates and tap **Sync**. Keep the app open until it finishes.

## Limits

- Sync stops if the app goes to the background for long. Run it again to continue.
- If you edit a photo again after syncing it, the `_edited` copy on the drive is not replaced.
- After moving to a new device, photos may be copied a second time.
- Copies are not encrypted and keep the location saved in your photos.
