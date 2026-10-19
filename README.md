# K2 Fire TV Launcher

A customizable, remote-first Fire TV / Android TV launcher. **This does not automatically replace the Amazon Home button.** Amazon restricts Home interception; third-party workarounds are firmware-dependent.

## Features
- Native Android APK with offline HTML/CSS/JS UI
- Automatically discovers launchable installed apps
- D-pad / Select / Back remote navigation
- Favorites, ordering and tile density saved on-device
- Launches installed applications with Android PackageManager
- Reset layout, reload installed apps
- GitHub Actions builds downloadable debug APKs

## Install on Fire TV
1. In **Settings → My Fire TV → About**, identify your Fire OS version. Developer Options may require selecting the device name repeatedly.
2. Enable **ADB debugging** and permit app installation from the installer you use.
3. On your computer, install Android platform tools and connect both devices to the same Wi-Fi.
4. Find your Fire TV IP in **Settings → My Fire TV → About → Network**.
5. Run:
   ```sh
   adb connect FIRE_TV_IP:5555
   adb install -r app-debug.apk
   adb shell monkey -p com.k2.firetvlauncher 1
   ```
6. Open **K2 Launcher** from Your Apps & Channels.

## Build without Android Studio
Open GitHub → Actions → **Build Fire TV APK** → Run workflow. Download the artifact after the workflow completes, unzip it, and install `app-debug.apk` with ADB. You can also run `gradle assembleDebug` locally with Android SDK 35 and JDK 17.

## Home button behavior
- **By default**, Home returns to Amazon's launcher. This APK does not claim otherwise.
- On *some* Fire OS 7/8 versions, community projects such as [Home on Fire](https://github.com/toolicious/home-on-fire) may redirect Home to this app. Check compatibility with your **exact firmware** before attempting setup.
- On Vega OS or firmware that blocks remapping, launch K2 from the app list instead.
- Keep access to the original Amazon Home and Settings. Do not disable system packages or rely on undocumented ADB commands.

## Editing
The TV interface is `app/src/main/assets/index.html`. Native app discovery and launching are in `MainActivity.java`. Changes to the UI require rebuilding the APK. This initial release stores configuration locally on the Fire TV; phone-based remote editing is not yet implemented.

## Notes
- Streaming providers may block deep links; this launcher opens their installed apps, not individual shows.
- Apps without a launchable Android activity won't appear.
- App labels are retrieved from installed packages. The UI uses letter-based tiles rather than app artwork.
- This repository is a clean replacement of the previous project.

## Detailed deployment (Windows 10/11)

### A. Build the APK in GitHub
1. Open https://github.com/sportomax1/firetv/actions
2. Select **Build Fire TV APK**. The workflow also runs automatically on pushes to `main`.
3. Select the newest workflow run. Wait for the **build** job to show a green check. If it fails, inspect the job logs; do not install an older artifact assuming it contains the latest fixes.
4. Scroll to **Artifacts** and download **K2-Fire-TV-Launcher-debug**.
5. Extract the ZIP to a folder such as `C:\\K2FireTV`. The extracted file should be `app-debug.apk`.

### B. Enable Fire TV debugging
1. On Fire TV, open **Settings → My Fire TV → About**. Record the device name and Fire OS version.
2. If **Developer Options** is hidden, select the device name seven times, then go back.
3. Open **Developer Options** and enable **ADB Debugging**. Allow installation from your chosen installer when required.
4. Under **About → Network**, record the Fire TV IP address.
5. Ensure your Windows PC and Fire TV are on the same local network. Guest Wi-Fi/client isolation can prevent connection.

### C. Install Android platform-tools
1. Download the official **SDK Platform-Tools for Windows** from https://developer.android.com/tools/releases/platform-tools
2. Extract to `C:\\platform-tools`.
3. Open Windows PowerShell in the extracted `platform-tools` folder.
4. Verify `./adb.exe version` (in PowerShell, use `.\\adb.exe version`).

### D. Connect and install
In PowerShell from `C:\\platform-tools`, substitute the actual TV IP:
```powershell
.\adb.exe connect 192.168.1.100:5555
.\adb.exe devices
.\adb.exe install -r "C:\K2FireTV\app-debug.apk"
.\adb.exe shell monkey -p com.k2.firetvlauncher 1
```
Accept the debugging authorization prompt on the Fire TV. If `unauthorized` appears, accept the prompt and rerun `adb devices`. If `offline`, disconnect/reconnect ADB. If the connection is refused, verify ADB debugging, IP address, and Wi-Fi isolation. ADB-over-network availability varies by device and firmware.

### E. Test on the TV
1. Confirm the app opens and displays installed apps.
2. Navigate with Up/Down/Left/Right; test moving across row boundaries.
3. Press Select on an app; confirm it launches.
4. Return to K2 from Fire TV's app list; test holding Select to toggle favorites.
5. Select **Favorites**, then **All Apps**.
6. Select **Customize**, change columns, select **Done**, reorder using D-pad, then press Back.
7. Restart K2 and verify favorites and ordering persisted.
8. Test Back when no menu is open. It should leave the app rather than trap the user.
9. Press the Fire remote's Home button. **Expect Amazon Home unless a separate compatible remapping solution has been installed.**

### F. Uninstall / rollback
```powershell
.\adb.exe shell am force-stop com.k2.firetvlauncher
.\adb.exe uninstall com.k2.firetvlauncher
```
Alternatively uninstall K2 Launcher from Fire TV's application management screen. This does not modify Amazon's stock launcher.

### G. Home-button redirection (optional, firmware-dependent)
This APK is a launchable application, **not** a system launcher replacement. First verify the exact Fire TV model, Fire OS version and firmware build. Only then consider third-party Home remapping such as https://github.com/toolicious/home-on-fire if the project explicitly supports that build. Avoid disabling Amazon system components. Do not attempt Fire OS ADB instructions on Vega OS devices.

### Known limitations
- Long-press Select is handled by JavaScript in WebView and needs testing with the actual Fire remote.
- Native app discovery excludes packages without an exported launch activity.
- The UI uses initials, not official app artwork.
- No phone-based layout editor or universal Home-button replacement is included.
- Debug APKs are for personal testing, not Play Store distribution.
