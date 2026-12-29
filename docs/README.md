# K2 Fire TV Control Center

GitHub Pages companion for the existing K2 Fire TV Android projects.

## Publish
Repository Settings → Pages → Deploy from a branch → `main` → `/docs`.

Site: https://sportomax1.github.io/firetv/

## Included
- TV simulator with 16:9 720p/1080p/4K presets, safe-area preview and keyboard/remote event simulation.
- Launcher preview based on the existing launcher UI conventions.
- Overlay Studio with browser-side profile CRUD, position/opacity/animation preview and JSON import/export.
- Links to the actual Android source files.
- Searchable Windows PowerShell command library and FAQ based on the repository README and recovered development command history.
- Release checklist and GitHub Actions links.

## Important boundaries
This is a static GitHub Pages app. It cannot execute ADB, Gradle, PowerShell or Android APIs, and cannot write to the Fire TV. Browser overlay profiles are stored in localStorage and exported as JSON; they are not synchronized to native Android SharedPreferences. Native Home-key interception, permissions, app discovery, foreground services, boot persistence and system overlay behavior still require physical Fire TV testing.

Do not put Wi-Fi credentials, GitHub tokens or private keys in this public repository/site.

## Native projects
- Launcher: `app/`, package `com.k2.firetvlauncher`
- Overlay: `overlay/`, package `com.k2.firetvoverlay`
- APK workflow: `.github/workflows/build-apk.yml`

## Command defaults
Last confirmed Windows development setup:
- Project: `$HOME\firetv`
- Gradle: `$HOME\build-tools\gradle-8.9\bin\gradle.bat`
- Android SDK: `$env:LOCALAPPDATA\Android\Sdk`
- Fire TV target: `192.168.0.3:5555`

Verify the device IP before running commands. Older IPs and obsolete test package names are intentionally not defaults.
