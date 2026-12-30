@echo off
title RentWheels - Stop Apache Kafka
set "KAFKA_HOME=%USERPROFILE%\tools\kafka_2.13-3.8.0"
echo Stopping Apache Kafka broker...
powershell -NoProfile -Command "Get-NetTCPConnection -LocalPort 9092 -State Listen -ErrorAction SilentlyContinue | ForEach-Object { Stop-Process -Id $_.OwningProcess -Force -ErrorAction SilentlyContinue }"
echo Kafka port 9092 cleared.
pause
