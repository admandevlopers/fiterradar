# Fighter Radar HC-05 Android app

## Build using GitHub on your tablet
1. Create a GitHub repository named `fighter-radar`.
2. Upload every file and folder in this project to the repository root. Include the hidden `.github` folder and its workflow.
3. Open the repository's Actions tab and run **Build Fighter Radar APK**.
4. When complete, open the run and download the `Fighter-Radar-APK` artifact. Extract it and install `app-debug.apk`.

## Use
Pair HC-05 first in Android Bluetooth settings (commonly PIN 1234 or 0000). Open the app and select HC-05 from the paired-device list. Arduino must send newline-terminated lines such as `RADAR,84,30`; `-1` means no echo.

This app uses Bluetooth Classic SPP. If it fails to connect, verify HC-05 is paired, powered, not connected elsewhere, and sending newline-terminated records.
