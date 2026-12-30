@echo off
title RentWheels - Apache Kafka 3.8.0 (KRaft)
setlocal

set "JAVA_EXE=C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot\bin\java.exe"
set "KAFKA_HOME=C:\kafka"
set "KAFKA_CONFIG=C:\kafka\config\kraft\rentwheels-server.properties"
set "KAFKA_DATA=C:\kafka-data"

if not exist "%KAFKA_HOME%\libs" (
    echo ERROR: Apache Kafka not found at %KAFKA_HOME%
    pause
    exit /b 1
)

if not exist "%KAFKA_DATA%\meta.properties" (
    echo Formatting Kafka KRaft storage directory...
    for /f "delims=" %%i in ('"%JAVA_EXE%" -Xmx256M -cp "%KAFKA_HOME%\libs\*" kafka.tools.StorageTool random-uuid') do set "CLUSTER_ID=%%i"
    "%JAVA_EXE%" -Xmx256M -cp "%KAFKA_HOME%\libs\*" kafka.tools.StorageTool format -t %CLUSTER_ID% -c "%KAFKA_CONFIG%"
)

echo ============================================================
echo   Apache Kafka 3.8.0 (KRaft Mode - NO Docker!)
echo   Broker: localhost:9092
echo   Keep this window open during your demo.
echo ============================================================
echo.
"%JAVA_EXE%" -Xmx512M -Xms256M "-Dlog4j.configuration=file:C:/kafka/config/log4j.properties" -cp "%KAFKA_HOME%\libs\*" kafka.Kafka "%KAFKA_CONFIG%"
