@echo off
setlocal EnableExtensions DisableDelayedExpansion
set "PATH=%SystemRoot%\System32;%SystemRoot%\System32\WindowsPowerShell\v1.0"
set "PSModulePath=%SystemRoot%\System32\WindowsPowerShell\v1.0\Modules"
cd /d "%SystemRoot%\System32" || exit /b 1
set "CHECK=0"
if /i "%~1"=="--self-check" set "CHECK=1"
set "VERSION=0.16.0"
set "HASH=d5f448f83deef5d8b47625e51479317bee78552cf65e28ec360090414a42f72f"
echo Cockpit %VERSION% - Windows x64
if "%CHECK%"=="1" goto prepare
echo Jen pro vlastni zarizeni pri parkovani. Odpoj ostatni telefony i emulatory.
echo Nastroje Google a podepsane APK se stahnou a overi pomoci SHA-256.
echo Podminky Android SDK: https://developer.android.com/studio/terms
choice /C WUN /M "Pri souhlasu vyber W Wi-Fi, U diagnostika USB, N konec"
set "MODE=%ERRORLEVEL%"
if not "%MODE%"=="1" if not "%MODE%"=="2" exit /b 0
:prepare
set "WORK=%TEMP%\Cockpit-connect-%RANDOM%-%RANDOM%-%RANDOM%"
mkdir "%WORK%" || goto failed
cd /d "%WORK%" || goto failed
curl.exe -fsSL --proto "=https" --proto-redir "=https" --max-time 120 "https://dl.google.com/android/repository/platform-tools-latest-windows.zip" -o tools.zip || goto failed
powershell.exe -NoProfile -NonInteractive -Command "$ErrorActionPreference='Stop'; if((Get-FileHash tools.zip).Hash -ne '89d108360a3bf2924d3bea837239edaccc22fd6ff5befd3787c4348a9fe4f09d'){throw 'TOOL_HASH'}; Expand-Archive tools.zip tools" || goto failed
set "ADB=tools\platform-tools\adb.exe"
"%ADB%" version >nul || goto failed
curl.exe -fsSL --proto "=https" --proto-redir "=https" --max-time 120 "https://raw.githubusercontent.com/Adamcool25/SkodaOctaviaOps/builds/Cockpit-%VERSION%.apk" -o Cockpit.apk || goto failed
powershell.exe -NoProfile -NonInteractive -Command "if((Get-FileHash Cockpit.apk).Hash -ne $env:HASH){exit 1}" || goto failed
if "%CHECK%"=="1" (
  echo TOOLS_AND_APK_OK
  exit /b 0
)
"%ADB%" start-server || goto failed
if "%MODE%"=="2" goto usb
echo Stejna duveryhodna Wi-Fi. Na telefonu zapni Bezdratove ladeni.
choice /C ASP /M "A uz sparovano, S sparovat pomoci kodu, P prerusit"
if errorlevel 3 goto done
if not errorlevel 2 goto wifi
echo Na telefonu otevri Parovat zarizeni pomoci parovaciho kodu.
powershell.exe -NoProfile -Command "$target=(Read-Host 'Parovaci IP:port').Trim(); if($target -notmatch '^(?:[0-9]{1,3}\.){3}[0-9]{1,3}:[1-9][0-9]{0,4}$'){exit 1}; & $env:ADB pair $target; exit $LASTEXITCODE" || goto failed
:wifi
echo Zavri parovaci okno. Pro pripojeni pouzij IP a port z hlavni obrazovky Bezdratove ladeni.
timeout /t 3 /nobreak >nul
"%ADB%" get-state 2>nul | findstr /X "device" >nul && goto inspect
powershell.exe -NoProfile -Command "$target=(Read-Host 'Pripojovaci IP:port').Trim(); if($target -notmatch '^(?:[0-9]{1,3}\.){3}[0-9]{1,3}:[1-9][0-9]{0,4}$'){exit 1}; & $env:ADB connect $target *> $null; exit $LASTEXITCODE" || goto failed
goto inspect
:usb
echo Zapni USB ladeni, vypni bezdratove ladeni a pripoj jeden odemceny telefon nebo tablet.
echo Potvrd ladeni jen na duveryhodnem PC.
pause
:inspect
timeout /t 2 /nobreak >nul
powershell.exe -NoProfile -NonInteractive -Command "$rows=@(& $env:ADB devices -l | Where-Object {$_ -match '^\S+\s+(device|unauthorized|offline|authorizing|recovery|sideload|bootloader)\b'}); if($rows.Count -gt 1){echo 'VICE_ZARIZENI - ponech jen jedno';exit 1}; if(!$rows.Count){if($env:MODE -eq '2'){ $bad=Get-CimInstance Win32_PnPEntity -ErrorAction SilentlyContinue | Where-Object {$_.ConfigManagerErrorCode -eq 28 -and $_.PNPDeviceID -like 'USB\*' -and ($_.Name -match 'Android|ADB|Samsung' -or $_.PNPDeviceID -like 'USB\VID_04E8*')}; if($bad){echo 'USB_OVLADAC - chybi ovladac USB, over Spravce zarizeni a oficialni ovladac vyrobce'}else{echo 'USB_NENALEZENO - over datovy kabel, port, ladeni a ovladac ADB'}}else{echo 'WIFI_NENALEZENO - over sit, parovani a aktualni port'};exit 1}; $line=$rows[0]; if($line -match '\s(unauthorized|authorizing)\b'){echo 'NEPOVOLENO - odemkni telefon a potvrd ladeni';exit 1}; if($line -notmatch '^\S+\s+device\b'){echo 'OFFLINE - pripoj znovu';exit 1}; $wireless=$line -match '^\S+(:[0-9]+|_adb-tls-connect\._tcp\.?)\s'; if(($env:MODE -eq '1') -ne $wireless -or $line -match '^emulator-'){echo 'JINE_PRIPOJENI - zkontroluj zvoleny rezim';exit 1}; if($line -notmatch 'transport_id:(\d+)'){exit 1}; $id=$Matches[1]; $model=(& $env:ADB -t $id shell getprop ro.product.model); if(!$model -or $LASTEXITCODE -ne 0){exit 1}; Write-Host 'Pripojeno:' $model; Set-Content -Encoding ascii -Path target.txt -Value $id" || goto failed
set /p TARGET=<target.txt
choice /C AN /M "Nainstalovat Cockpit %VERSION% na uvedene zarizeni se zachovanim dat? A ano, N konec"
if not "%ERRORLEVEL%"=="1" goto done
powershell.exe -NoProfile -NonInteractive -Command "if((Get-FileHash Cockpit.apk).Hash -ne $env:HASH){throw 'APK_HASH'}; $result=(& $env:ADB -t $env:TARGET install -r Cockpit.apk 2>&1 | Out-String); if($LASTEXITCODE -eq 0 -and $result -match '(?m)^Success\s*$'){echo 'INSTALACE_OK';exit 0}; if($result -match 'INSTALL_(?:PARSE_)?FAILED_[A-Z0-9_]+'){Write-Host 'APK_CHYBA' $Matches[0]}else{echo 'INSTALACE_SELHALA - zkontroluj pripojeni'};exit 1" || goto failed
:done
echo Po zkousce vypni ladeni.
pause
exit /b 0
:failed
echo Kontrola se zastavila. Over pripojeni, internet, verzi nastroju a pravidla zarizeni.
echo Po zkousce vypni ladeni. Nesdilej kod parovani ani cely vypis.
if "%CHECK%"=="0" pause
exit /b 1
