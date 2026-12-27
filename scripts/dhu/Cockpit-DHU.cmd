@echo off
setlocal EnableExtensions DisableDelayedExpansion
set "PATH=%SystemRoot%\System32;%SystemRoot%\System32\WindowsPowerShell\v1.0"
set "PSModulePath=%SystemRoot%\System32\WindowsPowerShell\v1.0\Modules"
cd /d "%SystemRoot%\System32"
set "CHECK=0"
if /i "%~1"=="--self-check" set "CHECK=1"
echo Android Auto Desktop Head Unit 2.1 - Windows x64 - AutoPort
if "%CHECK%"=="1" goto prepare
echo Test Android Auto na PC, pouze pri parkovani. Neinstaluje Cockpit do telefonu.
echo Jen jeden telefon. W = Wi-Fi pres ADB, U = primy USB kabel, N = konec.
echo Pro Wi-Fi zapni bezdratove ladeni a v Android Auto spust server hlavni jednotky.
echo Telefon i PC musi byt na stejne duveryhodne siti.
echo Nastroj stahne originalni archiv Google do docasne slozky a overi SHA-256.
echo Podminky Android SDK: https://developer.android.com/studio/terms
choice /C WUN /M "Souhlasis s podminkami SDK a stazenim nastroju Google? W Wi-Fi, U USB, N konec"
set "MODE=%ERRORLEVEL%"
if not "%MODE%"=="1" if not "%MODE%"=="2" exit /b 0
:prepare
set "DHU_DIR=%TEMP%\Cockpit-DHU-%RANDOM%-%RANDOM%-%RANDOM%"
mkdir "%DHU_DIR%" || goto failed
cd /d "%DHU_DIR%" || goto failed
curl.exe --fail --location --silent --show-error --proto "=https" --proto-redir "=https" --max-time 120 "https://dl.google.com/android/repository/desktop-head-unit-windows-x64_r02.1.zip" -o google.zip || goto failed
powershell.exe -NoProfile -NonInteractive -Command "$ErrorActionPreference='Stop'; if ((Get-FileHash -LiteralPath 'google.zip' -Algorithm SHA256).Hash -ne '46f84b65b0862d5b548e46b976615a5db1853535732a728c875792ec166ae721') {throw 'DHU_HASH_MISMATCH'}; Expand-Archive -LiteralPath 'google.zip' -DestinationPath 'google'" || goto failed
cd google || goto failed
if not exist desktop-head-unit.exe goto failed
if not exist libusb-1.0.dll goto failed
if not exist config\default_wide.ini goto failed
if "%CHECK%"=="1" goto verify
if "%MODE%"=="1" goto wireless
echo Potvrd pripojeni Android Auto na telefonu, pokud se zobrazi dotaz.
desktop-head-unit.exe -c config\default_wide.ini -u
if errorlevel 1 goto failed
exit /b 0
:verify
desktop-head-unit.exe --help 2>&1 | findstr /C:"--usb" >nul || goto failed
echo DHU_USB_SUPPORTED
desktop-head-unit.exe --help 2>&1 | findstr /C:"--adb" >nul || goto failed
:wireless
curl.exe --fail --location --silent --show-error --proto "=https" --proto-redir "=https" --max-time 120 "https://dl.google.com/android/repository/platform-tools-latest-windows.zip" -o tools.zip || goto failed
powershell.exe -NoProfile -NonInteractive -Command "$ErrorActionPreference='Stop'; if ((Get-FileHash -LiteralPath 'tools.zip' -Algorithm SHA256).Hash -ne '89d108360a3bf2924d3bea837239edaccc22fd6ff5befd3787c4348a9fe4f09d') {throw 'ADB_HASH_MISMATCH'}; Expand-Archive -LiteralPath 'tools.zip' -DestinationPath 'tools'" || goto failed
set "ADB=tools\platform-tools\adb.exe"
"%ADB%" version >nul || goto failed
if "%CHECK%"=="1" (
  echo DHU_ADB_SUPPORTED
  exit /b 0
)
"%ADB%" start-server || goto failed
timeout /t 3 /nobreak >nul
"%ADB%" get-state 2>nul | findstr /X "device" >nul && goto connect
echo Pokud mas vice pripojenych zarizeni, odpoj ostatni a spust test znovu.
echo Zadej IP a port z hlavni obrazovky Bezdratove ladeni. Nepouzivej parovaci port.
powershell.exe -NoProfile -Command "$target=(Read-Host 'IP:port').Trim(); if($target -notmatch '^(?:[0-9]{1,3}\.){3}[0-9]{1,3}:[0-9]{1,5}$'){exit 1}; & $env:ADB connect $target *> $null; exit $LASTEXITCODE" || goto failed
timeout /t 2 /nobreak >nul
:connect
"%ADB%" get-state 2>nul | findstr /X "device" >nul || goto failed
rem Ask ADB to bind a free local port atomically. Only the phone port is fixed.
"%ADB%" forward --no-rebind tcp:0 tcp:5277 >dhu-port.txt || goto portfailed
findstr /R /X "[1-9][0-9]*" dhu-port.txt >dhu-number.txt || goto portfailed
set "DHU_PORT="
set /p DHU_PORT=<dhu-number.txt
if not defined DHU_PORT goto portfailed
if %DHU_PORT% GTR 65535 goto portfailed
echo Lokalni port DHU %DHU_PORT%. Potvrd pripojeni v Android Auto.
echo Po testu zavri okno DHU a nech tento skript dokoncit uklid.
desktop-head-unit.exe -c config\default_wide.ini -a 127.0.0.1:%DHU_PORT%
set "DHU_RESULT=%ERRORLEVEL%"
"%ADB%" forward --remove tcp:%DHU_PORT% || echo Varovani - nepodarilo se uvolnit port %DHU_PORT%.
if not "%DHU_RESULT%"=="0" goto failed
echo Zastav server hlavni jednotky a vypni bezdratove ladeni.
pause
exit /b 0
:portfailed
echo DHU_PORT - ADB nepridelilo volny port. Zkontroluj spojeni s telefonem a spust znovu volbu W.
pause
exit /b 1
:failed
echo DHU_CHYBA - zkontroluj internet, jeden sparovany telefon, server Android Auto, port 5277 nebo USB.
if "%CHECK%"=="0" pause
exit /b 1
