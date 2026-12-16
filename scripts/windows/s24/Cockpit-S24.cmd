@echo off
setlocal EnableExtensions DisableDelayedExpansion
set "PATH=%SystemRoot%\System32;%SystemRoot%\System32\WindowsPowerShell\v1.0"
set "PSModulePath=%SystemRoot%\System32\WindowsPowerShell\v1.0\Modules"
set "APK=%~dp0Cockpit-0.13.0.apk"
if "%~1"=="--self-check" echo APK %~dp0Cockpit-0.13.0.apk
set "APKHASH=2af029e172996d59384c1e332369dbda220d91ea95b62ac29f52906a96363048"
set "TOOLHASH=89d108360a3bf2924d3bea837239edaccc22fd6ff5befd3787c4348a9fe4f09d"
set "CHECK=0"
if /i "%~1"=="--self-check" set "CHECK=1"
cd /d "%SystemRoot%\System32"
echo Cockpit 0.13.0 - USB - Galaxy S24 Ultra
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
echo 3. Pripojte pouze odemceny Galaxy S24 Ultra pres USB.
"%ADB%" start-server || goto failed
:again
echo Na telefonu potvrdte ladeni USB jen pro svuj pocitac. Pak stisknete klavesu.
pause >nul
powershell.exe -NoProfile -NonInteractive -Command "$model=(& $env:ADB -d shell getprop ro.product.model 2>&1 | Out-String).Trim(); if ($LASTEXITCODE -ne 0) {if ($model -match 'unauthorized') {Write-Host 'USB_POTVRDIT - Na telefonu povolte ladeni pro tento pocitac.'} elseif ($model -match 'more than one') {Write-Host 'USB_VICE - Odpojte ostatni zarizeni.'} elseif ($model -match 'offline') {Write-Host 'USB_OFFLINE - Znovu pripojte telefon.'} else {Write-Host 'USB_CHYBA - Overte datovy kabel, USB ovladac Samsung a povoleni ladeni.'}; exit 2}; if ($model -notmatch '^SM-S928(B|U1?|N|W|Q|0)(/DS)?$|^SC-52E$|^SCG26$') {Write-Host 'JINY_MODEL - Galaxy S24 Ultra nerozpoznan.'; exit 1}; exit 0"
if errorlevel 2 (
  choice /C AN /M "Opakovat kontrolu pripojeni?"
  if errorlevel 2 goto failed
  if errorlevel 1 goto again
  goto failed
)
if errorlevel 1 goto failed
echo 4. Galaxy S24 Ultra pripojen. Data se nebudou mazat.
choice /C AN /M "Nainstalovat nebo aktualizovat Cockpit a spustit jej?"
if not "%errorlevel%"=="1" goto failed
powershell.exe -NoProfile -NonInteractive -Command "$result=(& $env:ADB -d install -r $env:APK 2>&1 | Out-String); if ($LASTEXITCODE -eq 0 -and $result -match 'Success') {Write-Host 'HOTOVO - Cockpit je nainstalovan.'; exit 0}; $code='BEZ_KODU'; if ($result -match 'INSTALL_(?:FAILED|PARSE_FAILED)_[A-Z0-9_]+') {$code=$Matches[0]}; Write-Host ('KOD '+$code); switch ($code) {'INSTALL_FAILED_INSUFFICIENT_STORAGE' {Write-Host 'Uvolnete misto v telefonu.'} 'INSTALL_FAILED_UPDATE_INCOMPATIBLE' {Write-Host 'Mozny konflikt podpisu. Pouzijte aktualizaci od puvodniho autora.'} 'INSTALL_FAILED_VERSION_DOWNGRADE' {Write-Host 'V telefonu je novejsi verze.'} 'INSTALL_FAILED_USER_RESTRICTED' {Write-Host 'Instalace zamitnuta. Zkontrolujte hlasku na telefonu, pripadne kontaktujte spravce.'} default {Write-Host 'Overte hlaseni na telefonu.'}}; exit 1"
if errorlevel 1 goto failed
"%ADB%" -d shell am start -W -n sk.cockpit/.Dashboard 2>nul | findstr /C:"Status: ok" >nul
if errorlevel 1 echo SPUSTENI_NEOVERENO - Otevrete Cockpit rucne.
echo Po testu vypnete ladeni USB.
pause
exit /b 0
:failed
if "%CHECK%"=="1" exit /b 1
echo Poslete pouze chybovy kod. Po testu vypnete ladeni USB.
pause
exit /b 1
