@echo off
setlocal
if not defined ADB set "ADB=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
if not defined TV set "TV=192.168.0.3:5555"
where node >nul 2>&1
if errorlevel 1 (
  echo Node.js is required. Install Node.js and reopen CMD.
  exit /b 1
)
node "%~dp0adb-bridge.cjs" "%ADB%" "%TV%"
exit /b %errorlevel%
