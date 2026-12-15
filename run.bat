@echo off
rem notion-cli launcher. The logic and Korean messages live in scripts\run.ps1.
rem This file stays ASCII-only: cmd misreads UTF-8 batch files after "call".
rem   run.bat      menu
rem   run.bat 1    check settings
rem   run.bat 2    stop, rebuild and run backend + frontend in the background
rem   run.bat 3    stop backend + frontend (free ports)
rem   run.bat 4    show recent logs (logs\backend.log, logs\frontend.log)
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\run.ps1" %*
exit /b %errorlevel%
