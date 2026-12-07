# GORU INSTA

GORU INSTA is an independent Android app shell that opens Instagram's official website in an in-app WebView.

## Features
- Opens the official Instagram website at https://www.instagram.com/.
- Normal Android status and navigation bars remain visible (not immersive/full-screen).
- Home, Back, Forward, Refresh, and Browser controls.
- WebView cookies, JavaScript, and DOM storage for the website's normal web experience.
- System file picker support for website upload flows.
- Loading progress and current website host display.
- Session/page state restoration where supported by Android WebView.

## Build
Push to `main` or run the **Build GORU INSTA APK** workflow manually in GitHub Actions. The debug APK is uploaded as an Actions artifact named `GORU-INSTA-debug-apk`.

## Important
- Instagram/Meta controls the website, sign-in, account creation, and available features. Some login or account features may block embedded browsers or require the official Instagram app/browser. Use the **Browser** control if the website does not work correctly inside the app.
- GORU INSTA does not collect Instagram passwords and is not affiliated with, endorsed by, or sponsored by Instagram or Meta.
- This project uses an original Android app shell; it does not copy or repackage Instagram Lite's proprietary source or APK.
