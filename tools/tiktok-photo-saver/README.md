# TikTok Shop Photo Saver

Android APK source for collecting publicly rendered product image URLs from a TikTok page the user opens, previewing candidates, and saving selected images to the phone.

## Build

The repository workflow builds a debug-signed APK on GitHub Actions:

1. Open the repository's Actions tab.
2. Select **Build TikTok Shop Photo Saver APK**.
3. Download the **tiktok-shop-photo-saver-apk** artifact from the completed run.

Or build locally with Android SDK API 36, JDK 17, and Gradle 9.9.3:

```sh
gradle --no-daemon assembleDebug
```

Output: `app/build/outputs/apk/debug/app-debug.apk`.

## Use

- Paste a TikTok Shop product URL, or use TikTok's Share action and choose this app.
- Let the page finish loading. If TikTok asks you to sign in or complete CAPTCHA, do it in the embedded browser.
- Scroll the product page so its photo gallery loads, then tap **사진 스캔**.
- Review/select the images and tap **선택한 사진 저장**.
- Images are saved to `Pictures/TikTokProductPhotos`.

The app only collects image URLs rendered by the opened page. TikTok may require sign-in, may block automated page access, and some product galleries load only after scrolling. Use the images only when you have permission to reuse them.
