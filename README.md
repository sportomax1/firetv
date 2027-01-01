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


## K2 Overlay v0.4 — on-demand sports scores

One APK, package `com.k2.firetvoverlay`. The existing `com.k2.firetvlauncher` launcher and double-Home service are unchanged. After installation, **K2 Scores** requests the sports ticker; **K2 Overlay Settings** is the full configuration screen (or use ADB to open settings explicitly). It includes a D-pad-friendly native settings screen, a single foreground scheduler, and independently configured overlay profiles. The computer is not needed for subsequent automatic displays.

### Ready-to-use defaults

| Profile | Active days / interval | Location | Appearance |
| --- | --- | --- | --- |
| Time & Weather | Daily at :00, :15, :30, :45; 5 seconds | Top left | Compact current time, temperature/weather icon and date; no sunrise/sunset; 50% dark background, 100% content |
| NFL ticker | Sunday only, every 15 minutes; one complete scroll; today's games | Bottom center | Compact horizontal games, league headers, slow 80 dp/s scroll, both teams and logos, quarter/clock or kickoff/final; 85% dark background |

The main screen has two overlay profiles, **Time & weather** and **Sports ticker**, with individual enable switches. Select one to edit the essential settings directly; no separate Content, Schedule or Appearance pages are required. Changes save automatically.

- **Time & weather:** compact top-left display with time, current temperature/weather icon and date. Sunrise/sunset and extended weather details are not shown by default. Settings include individual time, weather and date toggles, city/ZIP search using Open-Meteo, frequency, display duration, position and background opacity. The default location is Parker, CO. Clock time follows the Fire TV timezone. Existing 15-minute frequency and 5-second display duration are unchanged.
- **Sports ticker:** inline multi-select NFL, NBA, NHL, MLB, college football and men's college basketball; active weekdays; frequency or continuous mode; top/bottom/left/right; slow/normal/fast scroll; league dividers; background opacity. Scheduled mode shows one complete rotation; continuous mode repeats on selected days and yields to scheduled cards.
- **Startup:** automatic overlays master switch and start after Fire TV restart. Use Preview now to test your overlay immediately.
- **More settings:** preserves the older advanced controls, existing saved profiles, women's college basketball, favorite-team alerts, multiple profiles, custom schedules, filters, foreground opacity, sizing and animation. No saved profiles are removed. Existing v0.2 tickers receive league headers and the slow 80 dp/s default if their prior speed was 100; previously customized speeds remain. Existing weather positioning is preserved.

Game items use dynamically measured widths instead of fixed wide slots. With league dividers enabled, each league is grouped with one header; when disabled, headers are omitted and normal game ordering is retained. Team logos and score/status remain visible. The first four professional leagues and both college sports can be selected together. The system still uses a single window, so long finite tickers can delay other scheduled cards until their rotation finishes.

The first opening starts the service if automatic overlays are enabled and permission is granted. Fire OS may stop background apps, may not report TV/HDMI power state consistently, and may suppress overlays on protected screens. Startup after reboot and sustained operation must be tested on the actual device. On Android 12+ the overall window alpha is capped at 80% to respect Android touch-through rules; older Fire OS supports the independently chosen opacity levels.

### Update and install on Windows PowerShell

These commands assume the existing local Windows Gradle/SDK installation. Use your own device IP and keep the same debug signing key. Commit or stash any local edits before pulling.

```powershell
cd "$HOME\firetv"
git pull --ff-only
if ($LASTEXITCODE -ne 0) { throw "Git pull failed" }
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

The APK is also built by the existing **Build Fire TV APK** workflow, artifact `K2-Fire-TV-Overlay-debug` (when the run succeeds). Local Gradle builds preserve the previously installed debug signing key.

### Voice activation (experimental, no cloud or Alexa skill needed)

1. Update the existing overlay APK in place (same signing key); retain display-over-apps permission. Open **K2 Overlay Settings** once to choose leagues and confirm the sports preview works. On Fire TV firmware that exposes just one tile per package, use the explicit settings command below.
2. Start streaming a video, then hold the Alexa microphone button and say **"Open K2 Scores"**. Release the microphone button. If Alexa resolves the installed app and launches its main activity, the sports ticker is requested immediately. The launcher finishes without drawing a full-screen UI; Fire OS or the streaming app may still pause playback, switch tasks or suppress the overlay.
3. The request uses the first saved sports ticker (including custom leagues, placement, filters and duration) even if the automatic master switch, active days or quiet hours would normally prevent a scheduled display. If no sports ticker exists, a temporary default NFL ticker is used. No automatic settings are changed. The ticker dismisses using its existing preview timing.
4. If Alexa returns unrelated sports results, an Appstore search or cannot find the app, test a normal app tile launch and the explicit ADB launch from a playing video. Alexa uses Amazon's global voice service; sideloaded APK name discovery and routing are **not guaranteed**. The native app does not receive raw Alexa phrases. No cloud skill is installed or required for this experiment.

```powershell
# Existing $adb and $tv from setup above:
# Confirm Android resolves the app name to the headless scores entry point:
& $adb -s $tv shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.LEANBACK_LAUNCHER -p com.k2.firetvoverlay
# Run during video playback to isolate native behavior from Alexa discovery:
& $adb -s $tv shell am start -W -n com.k2.firetvoverlay/.ScoresLaunchActivity
# Direct settings access (always available via ADB):
& $adb -s $tv shell am start -n com.k2.firetvoverlay/.SettingsActivity
# Alternative manual request without launching any activity:
& $adb -s $tv shell am broadcast -a com.k2.firetvoverlay.SHOW_SCORES -n com.k2.firetvoverlay/.OverlayReceiver
# Watch for "Scores launcher invoked", "Manual scores requested", and "Overlay shown":
& $adb -s $tv logcat -s K2Overlay:I
```

Expected: the scores ticker overlays playback, later dismisses itself, and retains the previous automatic enable setting; repeat with automatic overlays off, no current games, and permission denied (settings should open). The activity is non-visual and uses the existing non-focusable overlay service. Confirm playback, repeated launches, weather schedules and the separate settings tile on the real device. ADB control remains permission-protected. Existing Home shortcuts and the standalone remote console are untouched.

Amazon documents [voice app launching for integrated video apps](https://developer.amazon.com/docs/fire-tv/voice-enable-your-app-and-content) and [sideloaded app launching](https://developer.amazon.com/docs/fire-tv/installing-and-running-your-app), but not guaranteed voice launch of arbitrary sideloaded utilities. Its [search documentation](https://developer.amazon.com/docs/fire-tv/implementing-search) notes general voice skills do not directly control native Fire TV apps. If direct launch fails, a separate authenticated cloud relay could be evaluated (skill → server → opt-in device client); that is not implemented here.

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

Build requirements: Gradle 8.9/JDK 17/Android SDK 35; min Android API 25, target 28 to retain Fire OS 6 support. Unit tests cover schedule defaults and active days, league grouping and header toggles, endpoint URLs, weather/daylight calculations, scoreboard parsing, filters, ranks, and profile duplication. Device-level setup, focus, scrolling, boot and persistence require physical Fire TV testing.

## K2 Remote Console (standalone)
Four quick Center / Select presses toggle a passive on-screen remote event console. Install only `K2-Fire-TV-Remote-Console-debug` if you want diagnostics without the launcher or weather/sports overlay. See [installation and testing](remoteconsole/README.md) or [the browser simulator](https://sportomax1.github.io/firetv/remote-console.html).
