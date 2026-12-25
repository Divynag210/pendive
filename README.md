# PhotoSync

iPhone app that copies the photos and videos taken between two dates to a pendrive.

The Android version is in [android/](android/README.md).

## What it does

- Pick a **From** and **To** date (use the same day twice for a single day).
- Pick a folder on the pendrive once; the app remembers it.
- Files are copied to `PhotoSync/yyyy-MM-dd/` on the drive.
- Syncing again only copies what is missing. Nothing is deleted from the phone or the drive.
- Originals are kept, including the video part of Live Photos and RAW files. Edited photos get an extra `_edited` copy.
- Photos stored only in iCloud are downloaded first (this uses your data or Wi-Fi).

## What you need

- iPhone or iPad on iOS 16 or later.
- A pendrive that fits the phone: USB-C for iPhone 15 and later; a Lightning drive or a
  Lightning to USB 3 Camera Adapter for older models.
- Drive formatted as **exFAT** (recommended), FAT32, APFS or Mac OS Extended. NTFS will not work.
  FAT32 cannot hold files over 4 GB.

## Build

iPhone apps can only be compiled on macOS.

### With a Mac

```sh
brew install xcodegen
xcodegen generate
open PhotoSync.xcodeproj
```

In Xcode choose your Team under *Signing & Capabilities* (a free Apple ID works; change the
bundle identifier if Xcode says it is taken), connect the iPhone and press Run.

### From Windows

1. Push this repository to GitHub. The **Build** workflow compiles it on a Mac runner.
2. In the repository's *Actions* tab, open the run and download `PhotoSync-unsigned-ipa`, then unzip it.
3. Sign and install the `.ipa` with a sideloading tool such as Sideloadly or AltStore. These
   third-party tools ask for your Apple ID, so consider using a separate one.
4. On the iPhone, turn on *Settings > Privacy & Security > Developer Mode*.

With a free Apple ID the app stops opening after 7 days and has to be installed again.
A paid Apple Developer account lasts a year.

## Use

1. Plug in the pendrive.
2. Open PhotoSync and allow access to **all** photos.
3. Tap **Choose pendrive folder**, then Browse, your drive, Open.
4. Set the dates and tap **Sync to pendrive**. Keep the app open until it finishes.

## Limits

- Sync stops if the app goes to the background for long. Run it again to continue.
- If you edit a photo again after syncing it, the `_edited` copy on the drive is not replaced.
- After moving to a new phone, photos may be copied a second time.
