@echo off
title RentWheels - Stop Services
echo Stopping all RentWheels services...
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\stop-local.ps1"
echo.
pause
