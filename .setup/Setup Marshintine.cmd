@echo off
rem Double-click to set up Marshintine on this PC (Java 21, libraries, OneDrive pin), then open MarshLauncher.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0setup.ps1" -Launch
pause
