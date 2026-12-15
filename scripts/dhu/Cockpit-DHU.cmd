@echo off
setlocal EnableExtensions DisableDelayedExpansion
set "PATH=%SystemRoot%\System32;%SystemRoot%\System32\WindowsPowerShell\v1.0"
set "PSModulePath=%SystemRoot%\System32\WindowsPowerShell\v1.0\Modules"
cd /d "%SystemRoot%\System32"
set "CHECK=0"
if /i "%~1"=="--self-check" set "CHECK=1"
echo Android Auto Desktop Head Unit 2.1 - Windows x64
if "%CHECK%"=="1" goto prepare
echo Test Android Auto na PC, pouze pri parkovani. Neinstaluje Cockpit do telefonu.
echo Pripoj jediny odemceny telefon s Android Auto datovym USB kabelem.
echo Nastroj stahne originalni archiv Google do docasne slozky a overi SHA-256.
echo Podminky Android SDK: https://developer.android.com/studio/terms
choice /C AN /M "Souhlasis s podminkami SDK, stazenim a spustenim DHU pres USB? A ano, N konec"
if not "%ERRORLEVEL%"=="1" exit /b 0
:prepare
set "DHU_DIR=%TEMP%\Cockpit-DHU-%RANDOM%-%RANDOM%-%RANDOM%"
mkdir "%DHU_DIR%" || goto failed
cd /d "%DHU_DIR%" || goto failed
curl.exe --fail --location --silent --show-error --proto "=https" --proto-redir "=https" --max-time 120 "https://dl.google.com/android/repository/desktop-head-unit-windows-x64_r02.1.zip" -o google.zip || goto failed
powershell.exe -NoProfile -NonInteractive -Command "$ErrorActionPreference='Stop'; if ((Get-FileHash -LiteralPath 'google.zip' -Algorithm SHA256).Hash -ne '46f84b65b0862d5b548e46b976615a5db1853535732a728c875792ec166ae721') {throw 'DHU_HASH_MISMATCH'}; Expand-Archive -LiteralPath 'google.zip' -DestinationPath 'google'" || goto failed
cd google || goto failed
if not exist desktop-head-unit.exe goto failed
if not exist libusb-1.0.dll goto failed
if "%CHECK%"=="1" goto verify
echo Potvrd pripojeni Android Auto na telefonu, pokud se zobrazi dotaz.
desktop-head-unit.exe -u
if errorlevel 1 goto failed
exit /b 0
:verify
desktop-head-unit.exe --help 2>&1 | findstr /C:"--usb" >nul || goto failed
echo DHU_USB_SUPPORTED
exit /b 0
:failed
echo DHU_CHYBA - zkontroluj internet, USB, dostupnost Android Auto a pravidla spravce.
if "%CHECK%"=="0" pause
exit /b 1
