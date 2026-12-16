@echo off
setlocal EnableExtensions DisableDelayedExpansion
set "PATH=%SystemRoot%\System32;%SystemRoot%\System32\WindowsPowerShell\v1.0"
set "PSModulePath=%SystemRoot%\System32\WindowsPowerShell\v1.0\Modules"
set "APK=%~dp0Cockpit-0.14.0.apk"
if "%~1"=="--self-check" echo APK %~dp0Cockpit-0.14.0.apk
set "APKHASH=c0313c9e334fdade562aaa46be420423afae00fe7e595e99325ff7e6b831e857"
set "TOOLHASH=89d108360a3bf2924d3bea837239edaccc22fd6ff5befd3787c4348a9fe4f09d"
set "CHECK=0"
if /i "%~1"=="--self-check" set "CHECK=1"
cd /d "%SystemRoot%\System32"
echo Cockpit 0.14.0 - USB - T20S
echo 1. Kontrola celistvosti APK
powershell.exe -NoProfile -NonInteractive -Command "if (-not (Test-Path -LiteralPath $env:APK -PathType Leaf)) {Write-Host 'APK_MISSING'; exit 1}; $hash=[BitConverter]::ToString([Security.Cryptography.SHA256]::Create().ComputeHash([IO.File]::ReadAllBytes($env:APK))).Replace('-',''); if ($hash -ne $env:APKHASH) {Write-Host 'APK_MISMATCH'; exit 1}; exit 0"
if errorlevel 1 (
  echo APK_CHYBA - Rozbalte cely ZIP vcetne APK. Zkontrolujte soubor.
  goto failed
)
echo 2. Stazeni Google Platform Tools a overeni SHA-256
set "WORK=%TEMP%\Cockpit-%RANDOM%-%RANDOM%-%RANDOM%"
mkdir "%WORK%" || goto failed
set "ZIPFILE=%WORK%\tools.zip"
curl.exe --fail --silent --show-error --location --proto "=https" --proto-redir "=https" --max-time 120 "https://dl.google.com/android/repository/platform-tools-latest-windows.zip" -o "%ZIPFILE%"
if errorlevel 1 (
  echo STAZENI_CHYBA - Nelze stahnout nastroje Google.
  goto failed
)
powershell.exe -NoProfile -NonInteractive -Command "$ErrorActionPreference='Stop'; if ([BitConverter]::ToString([Security.Cryptography.SHA256]::Create().ComputeHash([IO.File]::ReadAllBytes($env:ZIPFILE))).Replace('-','') -ne $env:TOOLHASH) {exit 1}; Add-Type -AssemblyName System.IO.Compression.FileSystem; [IO.Compression.ZipFile]::ExtractToDirectory($env:ZIPFILE,$env:WORK)"
if errorlevel 1 (
  echo NASTROJE_CHYBA - Google mohl zmenit verzi. Nic nebylo spusteno.
  goto failed
)
set "ADB=%WORK%\platform-tools\adb.exe"
"%ADB%" version || goto failed
if "%CHECK%"=="1" exit /b 0
echo 3. Pripojte jen odemceny T20S datovym USB kabelem.
echo Na tabletu potvrdte ladeni USB pouze pro vlastni duveryhodny pocitac.
"%ADB%" start-server
:again
echo Po potvrzeni stisknete klavesu.
pause >nul
powershell.exe -NoProfile -NonInteractive -Command "$model=(& $env:ADB -d shell getprop ro.product.model 2>$null); if ($LASTEXITCODE -ne 0) {exit 2}; if ((''+$model).Trim() -ne 'T20S') {exit 1}"
if errorlevel 2 (
  echo USB_CHYBA - Zkontrolujte kabel, ovladac a potvrzeni na tabletu.
  choice /C AN /M "Opakovat kontrolu pripojeni?"
  if errorlevel 2 goto failed
  goto again
)
if errorlevel 1 (
  echo JINY_MODEL - Ocekavan pouze T20S. Instalace zastavena.
  goto failed
)
echo 4. Overeny model T20S. Aplikace se nebude odinstalovavat.
choice /C AN /M "Nainstalovat nebo aktualizovat Cockpit na vlastnim tabletu?"
if errorlevel 2 goto failed
powershell.exe -NoProfile -NonInteractive -Command "$result=(& $env:ADB -d install -r $env:APK 2>&1 | Out-String); if ($LASTEXITCODE -eq 0 -and $result -match 'Success') {Write-Host 'HOTOVO - Cockpit je nainstalovan.'; exit 0}; if ($result -match 'INSTALL_(?:FAILED|PARSE_FAILED)_[A-Z0-9_]+') {Write-Host ('KOD '+$Matches[0])} else {Write-Host 'KOD BEZ_KODU'}; exit 1"
if errorlevel 1 goto failed
echo Po testu vypnete ladeni USB.
pause
exit /b 0
:failed
if "%CHECK%"=="1" exit /b 1
echo Poslete pouze chybovy kod. Po testu vypnete ladeni USB.
pause
exit /b 1
