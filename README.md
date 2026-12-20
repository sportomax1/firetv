# K2 Fire TV Launcher

A remote-first, streaming-only launcher for Fire OS (Android-based devices). The stock Amazon launcher remains installed and available.

## Version 1.1
- One alphabetically sorted grid of detected, installed streaming services: Amazon Prime Video, YouTube, YouTube TV, Netflix, Disney+, Hulu, Max, Peacock, live TV, sports and more.
- Large 4-column TV layout; Settings allows 3, 4 or 5 columns.
- Uses installed app banners or icons when provided, with a letter fallback.
- Select opens an app. Hold Select to favorite it. Favorites retain alphabetical order. Existing favorites from v1 migrate automatically.
- Refresh rechecks installed apps. Non-streaming utilities, games and music are hidden. Some uncommon streaming apps may require an addition to the recognized-service list in `app/src/main/assets/streaming.js`.
- Optional double-Home accessibility shortcut with status diagnostics. **Fire OS may reserve Home; the shortcut cannot be guaranteed on all firmware.**

## Build
Open [GitHub Actions](https://github.com/sportomax1/firetv/actions), choose **Build Fire TV APK**, and wait for the latest main-branch run to succeed. Download **K2-Fire-TV-Launcher-debug**, unzip it, and use the resulting `app-debug.apk`. Local builds require Gradle, JDK 17 and Android SDK 35.

## Install on Fire TV
1. On an Android-based Fire TV, go to **Settings → My Fire TV → About**. If Developer Options are hidden, highlight the device name and press Select seven times, then go back.
2. Enable **ADB Debugging** in Developer Options. Find the device's **IP Address** under **About → Network**; do not use the Gateway address. Connect the computer and Fire TV to the same local network.
3. Install Android SDK Platform Tools if needed. On Mac, `brew install android-platform-tools`. On Windows, download from https://developer.android.com/tools/releases/platform-tools and run `adb.exe` from the extracted folder.
4. Connect and install:
   ```sh
   adb connect FIRE_TV_IP:5555
   adb devices
   adb -s FIRE_TV_IP:5555 install -r app-debug.apk
   adb -s FIRE_TV_IP:5555 shell monkey -p com.k2.firetvlauncher 1
   ```
   Replace FIRE_TV_IP with the actual address and use the correct path to the downloaded APK. Accept the authorization prompt on the TV. If the existing APK has a different signing key, Android may reject the update; uninstalling the old APK would erase its preferences, so do not do that automatically.

## Enable and test double Home
1. Open K2 Launcher → Settings → Accessibility settings.
2. On Fire TV, find and enable **K2 Double Home Shortcut** (if available). This is opt-in and requests the Android accessibility key-filtering capability. No screen content is read, non-Home keys are not recorded, and no key is consumed.
3. Return to K2 → Settings. **Service connected** confirms that the service started, not that Fire OS forwards Home events.
4. Press Home once: the original Amazon Home screen should open. Press Home twice within about 0.7 seconds: K2 should reopen if the OS delivers both releases and permits the launch.
5. To diagnose using the Mac:
   ```sh
   adb -s FIRE_TV_IP:5555 logcat -s K2HomeShortcut:I
   ```
   Expected: service connection, HOME released, then Double Home detected; launch requested. If the connected service receives no HOME events, this firmware may reserve them. If another accessibility service already filters keys, that may also prevent delivery.
6. To disable the shortcut, turn the K2 service off in Accessibility. No Amazon packages need to be disabled or uninstalled.

Amazon documents Home as a system event that normal apps cannot capture (https://developer.amazon.com/docs/fire-tv/controller-behavior-guidelines.html). K2 requests accessibility filtering using the Android API; actual delivery of Home remains dependent on firmware. On blocked firmware, open K2 from Your Apps & Channels instead. Do not use these APK/ADB instructions on Vega OS.

## Test
- Confirm only installed streaming apps are shown and sorted A–Z; check YouTube TV is distinct from YouTube.
- D-pad moves focus across the grid, row boundaries and toolbar; Select launches an app.
- Hold Select to favorite, then open Favorites. Back restores the full grid.
- Use Settings to change 3–5 columns, open accessibility settings, and check that the shortcut status is accurate.
- Press Back from the main screen to leave K2. Press Home once to verify Amazon Home remains available.
- Confirm double Home with a physical remote and inspect logs if needed.
- The APK and the shortcut require an actual Fire TV for device-level verification.

## Rollback
Disable the shortcut in Accessibility first; then uninstall K2 using Fire TV application management or `adb uninstall com.k2.firetvlauncher`. This erases K2 preferences but leaves the original Amazon launcher installed.

## Editing
The TV UI is `app/src/main/assets/index.html`, streaming app detection is `app/src/main/assets/streaming.js`, Android discovery and launches are in `MainActivity.java`, and the optional shortcut is in `HomeDoublePressService.java`. Rebuild after editing these files.
