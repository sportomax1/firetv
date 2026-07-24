# K2 Fire Test

Private Fire TV test app with two tabs:

- **Pong** — Fire TV remote friendly Pong game. Use Up/Down to move, Select to pause/resume.
- **Parker 7-Day Weather** — Forecast for Parker, Colorado using the free Open-Meteo API.

## Build APK in GitHub

1. Open this repo on GitHub.
2. Go to **Actions**.
3. Open **Build Fire TV APK**.
4. Run the workflow, or push to `main`.
5. Open the finished workflow run.
6. Download the artifact named `k2-fire-test-debug-apk`.
7. Extract the ZIP to get `app-debug.apk`.

## Install on Fire TV with Downloader

1. On Fire TV, install **Downloader** from the Amazon Appstore.
2. Enable unknown app installs for Downloader:
   - Settings → Device and Software → Developer Options → Install Unknown Apps → Downloader → On
3. Upload `app-debug.apk` somewhere with a direct download link.
4. Open Downloader on Fire TV.
5. Enter the APK URL and install.

## Install with ADB from a computer

```bash
adb connect FIRE_TV_IP_ADDRESS
adb install -r app-debug.apk
```

## Weather source

Open-Meteo forecast API for Parker, Colorado:

- Latitude: `39.5186`
- Longitude: `-104.7614`
