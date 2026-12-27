@echo off
setlocal
set "ANDROID_HOME=E:\Android\Sdk"
set "ANDROID_SDK_ROOT=E:\Android\Sdk"
rem Emulator overlays (.qcow2, several GB with -read-only) go to E:, for this process only.
set "TEMP=E:\Android\temp"
set "TMP=E:\Android\temp"
if not exist "%TEMP%" mkdir "%TEMP%"
rem Usage: run_emulator.bat [emulator arguments]. Without arguments it opens Medium_Phone.
if "%~1"=="" (
  start "" "E:\Android\Sdk\emulator\emulator.exe" -avd Medium_Phone
) else (
  start "" "E:\Android\Sdk\emulator\emulator.exe" %*
)
