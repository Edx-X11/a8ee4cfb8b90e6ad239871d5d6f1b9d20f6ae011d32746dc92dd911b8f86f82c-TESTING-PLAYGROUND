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
if not defined MARSHINTINE_MEMORY if exist "memory.env" for /f "tokens=2 delims==" %%M in ('findstr /b "MARSHINTINE_MEMORY=" "memory.env"') do set "MARSHINTINE_MEMORY=%%M"
if not defined MARSHINTINE_MEMORY set "MARSHINTINE_MEMORY=2G"
rem v0.1.167: `restart` ends Java with code 3 and the server starts again; a downloaded update (updates\next)
rem is moved into place first, the old files kept in updates\previous. Settings, realms and plugins are never touched.
:start
if exist "updates\next\lib" (
  echo Applying the downloaded update
  if exist "updates\previous" rmdir /s /q "updates\previous"
  mkdir "updates\previous"
  for %%D in (lib data scripts structures) do (
    if exist "updates\next\%%D" (
      if exist "%%D" move "%%D" "updates\previous\%%D" >nul
      move "updates\next\%%D" "%%D" >nul
    )
  )
  if exist "updates\next\version.txt" copy /y "updates\next\version.txt" "version.txt" >nul
  rmdir /s /q "updates\next"
)
"%JAVA%" -Xms512M -Xmx%MARSHINTINE_MEMORY% -Djava.awt.headless=true -cp "lib\*" xyz.etworks.marshintine.MarshintineSafeLauncher --server --portable %*
if %ERRORLEVEL% EQU 3 (
  echo Restarting the server...
  goto start
)
if errorlevel 1 pause
endlocal
