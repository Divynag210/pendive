# Publishing on Google Play

Checked against Google's published rules in December 2026. Google decides what it approves,
and the rules change, so check them again when you submit.

## Already done in the app

| Rule | How it is met |
| --- | --- |
| Target a recent Android version | Targets Android 17 (API 37); the minimum for new apps is API 36 |
| Disclosure and consent before permissions | "Before you start" screen; only the agree button counts |
| Privacy policy in the app | **Privacy** button, readable offline |
| Ask for as little as possible | No internet permission; old storage permission only up to Android 12L |
| Partial photo access (Android 14+) | Works with only the selected photos, and says so |
| User control over data | **Privacy > Forget my choices** |
| Settings not backed up or transferred | Backup and device transfer turned off |

## What you still need to do

1. **Play Console account** in your own name, with Google's identity checks.
2. **Sign the release bundle** with your own upload key. Keep the key and its password
   private and never commit them.
3. **Privacy policy URL**:
   `https://github.com/Divynag210/pendive/blob/android-17/android/privacy/PRIVACY.md`
   (update it here and in `Privacy.kt` if you merge or delete the branch).
4. **Data safety form**: no data collected, no data shared. Google counts data as collected
   only when it leaves the device, and this app has no network access.
5. **Photo and video permissions declaration** (see below).
6. Store listing, content rating, target audience, and any testing Google requires for your
   account type.

## The permissions declaration is the main risk

Google keeps `READ_MEDIA_IMAGES` and `READ_MEDIA_VIDEO` for apps whose core purpose needs
broad access, and its published examples do not include backup apps. It may reject the app.

Text you can adapt:

> PhotoSync's only purpose is backing up photos and videos to a USB drive by date. The user
> picks a date range, and the app finds every photo and video taken in it, including new
> ones on later runs, and copies those not yet on the drive. The Android photo picker cannot
> select by date or find new items, so the user would have to choose hundreds of files by
> hand each time.

If Google declines, the alternative is to remove those permissions and use the photo picker,
which means giving up selection by date.
