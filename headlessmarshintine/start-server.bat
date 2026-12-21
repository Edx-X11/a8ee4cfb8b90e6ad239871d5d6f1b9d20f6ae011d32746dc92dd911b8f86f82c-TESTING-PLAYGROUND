@echo off
rem Marshintine headless server - Windows.
rem   start-server.bat           start with marshintine_server_properties.prop (written on the first start)
rem   start-server.bat --open    any flag here overrides the file (see README.md)
rem Everything the server writes (realms, settings, bans, logs) stays in this folder.
rem Memory: set MARSHINTINE_MEMORY (default 2G), e.g.  set MARSHINTINE_MEMORY=4G
setlocal
cd /d "%~dp0"
set "JAVA=java"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "JAVA=%JAVA_HOME%\bin\java.exe"
where "%JAVA%" >nul 2>nul
if errorlevel 1 if not exist "%JAVA%" (
  echo Java 21 or newer is needed. Install it from https://adoptium.net and try again.
  pause
  exit /b 1
)
if not defined MARSHINTINE_MEMORY set "MARSHINTINE_MEMORY=2G"
"%JAVA%" -Xms512M -Xmx%MARSHINTINE_MEMORY% -Djava.awt.headless=true -cp "lib\*" xyz.etworks.marshintine.MarshintineSafeLauncher --server --portable %*
if errorlevel 1 pause
endlocal
