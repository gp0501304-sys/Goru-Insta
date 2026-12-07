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
- Floating proxy button with HTTP, HTTPS, and SOCKS5 proxy types.
- Save proxy hostname/IP, port, username, and password; proxy setting is remembered between app launches.
- Proxy username and password are stored using AndroidX encrypted shared preferences.
- Turn the proxy ON or OFF from the floating control.

## Proxy notes
- Proxy override is applied to WebView requests made by GORU INSTA, not all traffic from the phone or other apps.
- Proxy support depends on the Android System WebView version and its proxy-override feature.
- HTTP proxy authentication credentials are supplied when WebView reports a matching HTTP authentication challenge. Availability depends on the proxy and WebView implementation.
- AndroidX WebView's standard proxy override API does not expose SOCKS5 username/password authentication; credentials are saved but cannot be guaranteed to authenticate SOCKS5 proxies.
- The ON/OFF label reports the saved proxy setting, not a verified test of the proxy server's availability.

## Build
Push to `main` or run the **Build GORU INSTA APK** workflow manually in GitHub Actions. The debug APK is uploaded as an Actions artifact named `GORU-INSTA-debug-apk`.

## Important
- Instagram/Meta controls the website, sign-in, account creation, and available features. Some login or account features may block embedded browsers or require the official Instagram app/browser. Use the **Browser** control if the website does not work correctly inside the app.
- GORU INSTA does not collect Instagram passwords and is not affiliated with, endorsed by, or sponsored by Instagram or Meta.
- This project uses an original Android app shell; it does not copy or repackage Instagram Lite's proprietary source or APK.
