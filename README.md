# K2 Fire TV Launcher

A customizable, remote-first Fire TV / Android TV launcher. **This does not automatically replace the Amazon Home button.** Amazon restricts Home interception; third-party workarounds are firmware-dependent.

## Features
- Native Android APK with offline HTML/CSS/JS UI
- Automatically discovers launchable installed apps
- D-pad / Select / Back remote navigation
- Favorites, ordering, tile density and wallpaper color saved on-device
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
- App labels/icons are retrieved from the installed packages. The UI uses letter-based tiles for consistent performance.
- This repository is a clean replacement of the previous project.
