# K2 Remote Console

Standalone diagnostic APK for Android-based Fire TV, including the AFTMM / Fire TV Stick 4K. No dependencies on K2 Launcher or K2 Overlay. Nothing appears automatically, and no boot receiver or network permission is requested. The optional ADB bridge requests Android overlay permission.

## Fire OS 6 / AFTMM: ADB bridge (recommended)

Version 1.1 adds a Windows monitor for Fire OS 6 devices where the accessibility service does not bind. Keep ADB debugging enabled, the PC awake, and both on the same trusted local network. Requires Node.js. Run from the repository:

    git pull
    set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
    set "ADB=%ANDROID_HOME%\platform-tools\adb.exe"
    set "TV=192.168.0.3:5555"
    "%USERPROFILE%\build-tools\gradle-8.9\bin\gradle.bat" :remoteconsole:assembleDebug && "%ADB%" connect %TV% && "%ADB%" -s %TV% install -r "remoteconsole\build\outputs\apk\debug\remoteconsole-debug.apk" && remoteconsole\start-remote-console.cmd

The monitor grants overlay permission only to K2 Remote Console, finds the Amazon Fire TV Remote input device and watches its raw events. It runs until Ctrl+C, which hides the console. Four quick physical Center (KEY_KPENTER) taps show/hide the panel. A two-minute idle safety timeout also hides the panel. No accessibility service is required in this mode. Use only one mode at a time; disable K2 accessibility if previously enabled. No button events are saved or uploaded. Power/mic were not observed in the AFTMM sample. On a lost ADB connection, restart the monitor. Diagnose overlay permission/display with `adb -s 192.168.0.3:5555 logcat -d -s K2AdbConsole:I`.

## Trigger

Four short presses of the round Center / Select button (Android DPAD_CENTER or ENTER) within three seconds, with no more than one second between completed presses. Each must have a separate down/up pair; holding a button or pressing a different detected key resets the sequence. Four more presses hide it. All received keys, including the trigger, pass through to the current app.

While visible, the upper-right panel displays the latest 12 events (newest first): local timestamp, Android key name and code, DOWN/UP, repeat count or hold duration, and milliseconds since the preceding event (Δ). No key history is kept hidden, written to disk, uploaded, or sent to logcat. No screen content is inspected. The service is disabled until the owner enables it. The overlay uses Android's accessibility overlay type and does not need SYSTEM_ALERT_WINDOW.

## Build and install (Windows CMD)

Download the K2-Fire-TV-Remote-Console-debug artifact from the latest successful [Build Fire TV APK run](https://github.com/sportomax1/firetv/actions/workflows/build-apk.yml) and extract remoteconsole-debug.apk. Or build from the repository:

    cd /d "%USERPROFILE%\firetv"
    git pull
    "%USERPROFILE%\build-tools\gradle-8.9\bin\gradle.bat" :remoteconsole:assembleDebug

From the repository, with ADB debugging enabled on the Fire TV and its existing local network address:

    set "ADB=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
    set "TV=192.168.0.3:5555"
    "%ADB%" connect %TV%
    "%ADB%" -s %TV% install -r "remoteconsole\build\outputs\apk\debug\remoteconsole-debug.apk"
    "%ADB%" -s %TV% shell am start -n com.k2.firetvremoteconsole/.MainActivity

If using the artifact, substitute the path to the extracted APK.

Enable **K2 Remote Console** in Fire TV Accessibility settings using the app's setup screen. If the service is not listed, use the next steps only with owner consent. Do not enable more than one key-filtering accessibility service; Android only delivers filtered key events to one service at a time.

To inspect:

    "%ADB%" -s %TV% shell settings get secure enabled_accessibility_services
    "%ADB%" -s %TV% logcat -s K2RemoteConsole:I

If the settings command reports null or an empty value (no other accessibility services), the owner can enable just K2 Remote Console with:

    "%ADB%" -s %TV% shell settings put secure enabled_accessibility_services com.k2.firetvremoteconsole/com.k2.firetvremoteconsole.RemoteConsoleService
    "%ADB%" -s %TV% shell settings put secure accessibility_enabled 1

If there are existing services, do not overwrite the list; enable K2 via Settings, or preserve the existing colon-delimited components and append the K2 component. Disabling other services may affect accessibility features.

## Test

Open a harmless screen and press Center four times rapidly. The overlay should appear, then record each detected remote event. Press four more times to hide. Normal app navigation continues. Test all physical buttons: Fire OS may reserve Home, Power, microphone and volume/mute (or the remote may send some commands over IR/CEC). Those unavailable events cannot be logged. ADB is needed for installation/diagnostics, not for the service at runtime.

The [browser simulator](https://sportomax1.github.io/firetv/remote-console.html) mirrors the trigger rules and approximate TV layout; it does not prove Fire OS actually delivers a key. Test the real device before relying on the shortcut.

## Remove

    "%ADB%" -s %TV% uninstall com.k2.firetvremoteconsole
    "%ADB%" -s %TV% shell pm list packages | findstr /I "k2"

Disable K2 Remote Console through Accessibility settings if you want to keep the app installed but stop monitoring. No Amazon packages are modified.
