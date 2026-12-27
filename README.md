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


## K2 Overlay v0.2 — independent TV overlays

One APK, package `com.k2.firetvoverlay`. The existing `com.k2.firetvlauncher` launcher and double-Home service are unchanged. After installation, open **K2 Overlay** from Your Apps & Channels (or use ADB to open settings). It includes a D-pad-friendly native settings screen, a single foreground scheduler, and independently configured overlay profiles. The computer is not needed for subsequent automatic displays.

### Ready-to-use defaults

| Profile | Active days / interval | Location | Appearance |
| --- | --- | --- | --- |
| Time & Weather | Daily at :00, :15, :30, :45; 5 seconds | Center right | Parker CO temperature, current time, conditions, sunrise/sunset; 50% dark background, 100% content |
| NFL ticker | Sunday only, every 15 minutes; one complete scroll; today's games | Bottom center | Horizontal, live first, both teams and logos, quarter/clock or kickoff/final; 85% dark background |
| Favorite teams | Disabled initially; score/state changes when enabled | Top right | 8 seconds; NFL DEN/CLE, NBA DEN, NHL COL, MLB COL, CFB CSU, NCAAM DUKE |

Other college/pro leagues are available through **Add overlay** presets or selecting multiple leagues in an existing profile: NBA, NHL, MLB, NCAA football, NCAA men's basketball, NCAA women's basketball. CFB presets start with Saturdays; other leagues daily. Profiles can be duplicated, renamed, disabled, deleted, or previewed regardless of the automatic schedule.

### Configure from the Fire TV remote

- **Schedule:** 15–240 minute increments; days and active hours per profile; duration; complete ticker rotations or continuous display; priority. Favorite-team score/state-change polling is once a minute when enabled. The first successful sample establishes a baseline and never creates a false score alert.
- **Appearance:** eight edge/corner locations; top/bottom and left/right ticker placement; auto or manually chosen horizontal/vertical scroll direction, speed, width, height, screen margins, background and content opacity, text/logo scale, background/text colors, rounded corners, entrance/exit animations. Changing ticker position chooses sensible horizontal/vertical size defaults, which you can then adjust.
- **Weather:** clock, conditions, temperature, sunrise/sunset, feels-like, high/low, daylight remaining, Fahrenheit/Celsius, horizontal/vertical layout, configurable location label and latitude/longitude. The current clock follows the device timezone; daylight times follow the weather location.
- **Sports:** any combination of leagues, all/live/final/upcoming/favorite/Top 25 filters, today-only switch, live-first/chronological/favorites-first/league ordering, college ranks and logos, favorite team list using comma-separated `league:abbreviation` or plain abbreviations. To create different days/times per league, add or duplicate a profile.
- **General:** master on/off, startup after reboot, quiet hours, reset defaults. Equal active-hour endpoints mean all day; equal quiet-hour endpoints mean quiet all day. Scheduled displays pause while Settings is open or when Android reports the device screen asleep. Manual previews work in Settings.
- All enabled profiles share one scheduler and one non-touchable, non-focusable window at a time. Due cards are queued by priority (weather ahead of the ticker by default); continuous tickers yield to scheduled cards. Very long finite tickers may delay other due cards until the scroll completes. Continuous tickers refresh between complete cycles, at least one minute apart.

The first opening starts the service if automatic overlays are enabled and permission is granted. Fire OS may stop background apps, may not report TV/HDMI power state consistently, and may suppress overlays on protected screens. Startup after reboot and sustained operation must be tested on the actual device. On Android 12+ the overall window alpha is capped at 80% to respect Android touch-through rules; older Fire OS supports the independently chosen opacity levels.

### Update and install on Windows PowerShell

If you already applied the ESPN URL fix locally, preserve that change in a stash before pulling; the update includes the same verified endpoint fix. These commands assume the existing local Windows Gradle/SDK installation. Use your own device IP and keep the same debug signing key.

```powershell
cd "$HOME\firetv"
git stash push -m "Local ESPN overlay POC fix" -- overlay/src/main/java/com/k2/firetvoverlay/OverlayData.java
git pull --ff-only
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$gradle = "$HOME\build-tools\gradle-8.9\bin\gradle.bat"
$adb = "$env:ANDROID_HOME\platform-tools\adb.exe"
$tv = "192.168.0.3:5555"
& $gradle --no-daemon :overlay:testDebugUnitTest :overlay:assembleDebug
if ($LASTEXITCODE -ne 0) { throw "Build or tests failed" }
& $adb connect $tv
& $adb -s $tv install -r "overlay\build\outputs\apk\debug\overlay-debug.apk"
if ($LASTEXITCODE -ne 0) { throw "Install failed" }
& $adb -s $tv shell appops set com.k2.firetvoverlay SYSTEM_ALERT_WINDOW allow
& $adb -s $tv shell am start -n com.k2.firetvoverlay/.SettingsActivity
```

The stash is deliberately not popped: the verified ESPN change is already incorporated into the update; any other edits to that file remain recoverable in the stash.

The APK is also built by the existing **Build Fire TV APK** workflow, artifact `K2-Fire-TV-Overlay-debug` (when the run succeeds). Local Gradle builds preserve the previously installed debug signing key.

### Manual controls and diagnostics

```powershell
# Show the first enabled profile immediately (also works with automatic mode disabled).
& $adb -s $tv shell am broadcast --include-stopped-packages -a com.k2.firetvoverlay.SHOW -n com.k2.firetvoverlay/.OverlayReceiver
# Enable automatic scheduling / stop it / dismiss active overlay.
& $adb -s $tv shell am broadcast -a com.k2.firetvoverlay.START -n com.k2.firetvoverlay/.OverlayReceiver
& $adb -s $tv shell am broadcast -a com.k2.firetvoverlay.STOP -n com.k2.firetvoverlay/.OverlayReceiver
& $adb -s $tv shell am broadcast -a com.k2.firetvoverlay.HIDE -n com.k2.firetvoverlay/.OverlayReceiver
& $adb -s $tv logcat -d -s K2Overlay
```

Use Preview in Settings for any profile. Leave Settings using Home/Back; no ADB command or terminal loop is needed. Check that weather appears at the next quarter hour, that Sunday's ticker traverses one full rotation, that D-pad controls/corners/opacity work, and that the TV remote continues controlling playback. Disconnect ADB, then reboot and verify the overlay resumes at a scheduled interval. Disable the master switch to stop the foreground service. Uninstall only `com.k2.firetvoverlay` if reverting; leave the launcher installed.

### Data and compatibility

Open-Meteo provides current weather and daily daylight. ESPN's unofficial standard scoreboard URL is used without NFL date-range/limit parameters, reflecting the verified device fix; filter matching games locally. College feeds attempt expanded FBS/D1 scoreboards and fall back to the standard featured scoreboard if unavailable (ticker labels this partial coverage). Scores cached for 45 seconds, weather for 10 minutes, with limited stale fallback clearly indicated. Logo cache is bounded on disk/in memory; missing logos fall back to team abbreviations. No sample scores are displayed as live data. The test/control receiver is restricted to ADB shell and other callers with Android's DUMP permission.

Build requirements: Gradle 8.9/JDK 17/Android SDK 35; min Android API 25, target 28 to retain Fire OS 6 support. Unit tests cover schedule defaults and active days, endpoint URLs, weather/daylight calculations, scoreboard parsing, filters, ranks, and profile duplication. Device-level setup, focus, scrolling, boot and persistence require physical Fire TV testing.
