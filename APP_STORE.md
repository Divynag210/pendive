# Publishing the iOS app

Apple decides what it approves, and its rules change, so check them again when you submit.

## Already done in the app

| Requirement | How it is met |
| --- | --- |
| Explain data use before asking for permission | Welcome screen, then the system prompt |
| Clear reason on the permission prompt | `NSPhotoLibraryUsageDescription` |
| Privacy policy in the app | **Privacy** button, readable offline |
| Privacy manifest | `PhotoSync/PrivacyInfo.xcprivacy`: no tracking, no data collected |
| Limited photo access | Works with only the selected photos, with a **Change selection** button |
| Delete saved choices | **Privacy > Forget my choices** |
| Export compliance | Declares no non-exempt encryption |
| iPhone and iPad | Both, with a two-column layout on iPad |

## What you still need to do

1. Join the Apple Developer Program (paid, yearly).
2. In Xcode on a Mac, set your Team, choose a bundle identifier you own, then **Archive** and
   upload. The GitHub build is unsigned and cannot be submitted as it is.
3. In App Store Connect set:
   - **Privacy Policy URL**:
     `https://github.com/Divynag210/pendive/blob/ios-2/ios-privacy/PRIVACY.md`
     (update it here and in `PrivacyView.swift` if you merge or delete the branch).
   - **App Privacy**: "Data Not Collected". Apple counts data as collected only when it is
     sent off the device, and this app sends nothing.
4. Add screenshots for iPhone and iPad, a description, a support URL and an age rating.
5. Test on real devices with a real pendrive before submitting.
