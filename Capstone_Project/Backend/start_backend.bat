@echo off
title RentWheels - Start Backend Services
echo ============================================================
echo   RentWheels - Starting All 11 Backend Microservices
echo ============================================================
echo.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\start-local.ps1" -BackendOnly
echo.
pause
