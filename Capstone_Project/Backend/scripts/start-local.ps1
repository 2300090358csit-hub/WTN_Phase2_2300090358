# ============================================================
# RentWheels - One-Command Local Launcher (No Docker Required)
# Automatically creates the 8 MySQL databases (via JDBC flag)
# and launches all 11 Spring Boot microservices + React app.
# ============================================================
param(
    [string]$DbHost = "127.0.0.1",
    [int]$DbPort = 3306,
    [string]$DbUser = "root",
    [string]$DbPassword = "",
    [string]$KafkaBootstrap = "localhost:9092",
    [switch]$FrontendOnly,
    [switch]$BackendOnly
)

$Root = Split-Path -Parent $PSScriptRoot
$JavaHome = "C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot"
$MavenCmd = "$env:USERPROFILE\tools\apache-maven-3.9.9\bin\mvn.cmd"
$NodeBin = "C:\Program Files\nodejs"

if (-not (Test-Path $JavaHome)) {
    $found = Get-ChildItem "C:\Program Files\Eclipse Adoptium" -Directory -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -like "jdk-21*" } | Select-Object -First 1
    if ($found) { $JavaHome = $found.FullName }
}

if (-not $FrontendOnly -and [string]::IsNullOrEmpty($DbPassword)) {
    $sec = Read-Host "Enter your MySQL password for '$DbUser'@${DbHost}:$DbPort" -AsSecureString
    $ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec)
    try {
        $DbPassword = [Runtime.InteropServices.Marshal]::PtrToStringAuto($ptr)
    } finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr)
    }
}

# Verify MySQL credentials before spawning 11 terminals
if (-not $FrontendOnly) {
    $mysqlExe = "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
    if (Test-Path $mysqlExe) {
        $env:MYSQL_PWD = $DbPassword
        try {
            & $mysqlExe -h $DbHost -P $DbPort -u $DbUser -e "SELECT 1;" | Out-Null
            if ($LASTEXITCODE -ne 0) {
                Write-Host "ERROR: Could not connect to MySQL at ${DbHost}:$DbPort as '$DbUser'. Check your password and try again." -ForegroundColor Red
                exit 1
            }
            Write-Host "MySQL connection verified!" -ForegroundColor Green
        } finally {
            Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
        }
    }
}

$DbMap = @{
    "auth-service"         = "auth_db"
    "user-service"         = "user_db"
    "vehicle-service"      = "vehicle_db"
    "booking-service"      = "booking_db"
    "payment-service"      = "payment_db"
    "notification-service" = "notification_db"
    "review-service"       = "review_db"
    "maintenance-service"  = "maintenance_db"
}

$env:JAVA_HOME = $JavaHome
$env:PATH = "$JavaHome\bin;$NodeBin;$env:USERPROFILE\tools\apache-maven-3.9.9\bin;$env:PATH"
$env:DB_USERNAME = $DbUser
$env:DB_PASSWORD = $DbPassword
$env:JWT_SECRET = "change_me_to_a_long_random_256bit_secret_key_for_rentwheels_2026"
$env:EUREKA_URL = "http://localhost:8761/eureka/"
$env:KAFKA_BOOTSTRAP_SERVERS = $KafkaBootstrap
$env:CORS_ALLOWED_ORIGINS = "http://localhost:5173,http://127.0.0.1:5173,http://localhost:3000"

if (-not $FrontendOnly) {
    $Services = @(
        "discovery-server",
        "api-gateway",
        "auth-service",
        "user-service",
        "vehicle-service",
        "booking-service",
        "payment-service",
        "notification-service",
        "review-service",
        "maintenance-service",
        "reporting-service"
    )
    foreach ($svc in $Services) {
        $svcDir = Join-Path $Root "services\$svc"
        $dbUrlLine = ""
        if ($DbMap.ContainsKey($svc)) {
            $dbName = $DbMap[$svc]
            $env:DB_URL = "jdbc:mysql://${DbHost}:${DbPort}/${dbName}?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
        } else {
            Remove-Item Env:DB_URL -ErrorAction SilentlyContinue
        }

        Write-Host "Starting $svc..." -ForegroundColor Cyan
        Start-Process -FilePath $MavenCmd -ArgumentList "spring-boot:run" -WorkingDirectory $svcDir -WindowStyle Minimized

        if ($svc -eq "discovery-server") {
            Write-Host "Waiting 12s for Eureka Discovery Server..." -ForegroundColor Yellow
            Start-Sleep -Seconds 12
        } elseif ($svc -eq "api-gateway") {
            Start-Sleep -Seconds 5
        } else {
            Start-Sleep -Seconds 2
        }
    }
    Remove-Item Env:DB_URL -ErrorAction SilentlyContinue
    Remove-Item Env:DB_PASSWORD -ErrorAction SilentlyContinue
}

if (-not $BackendOnly) {
    $FeDir = Join-Path $Root "..\Frontend\rentwheels-client"
    Write-Host "Starting React frontend on http://localhost:5173 ..." -ForegroundColor Green
    Start-Process -FilePath "$NodeBin\npm.cmd" -ArgumentList "run", "dev" -WorkingDirectory $FeDir -WindowStyle Minimized
}

Write-Host ""
Write-Host "RentWheels backend services launched! Give them ~30-60s to register in Eureka:" -ForegroundColor Green
if (-not $BackendOnly) {
    Write-Host "  Web App:          http://localhost:5173" -ForegroundColor White
}
Write-Host "  API Gateway:      http://localhost:8080" -ForegroundColor White
Write-Host "  Eureka Dashboard: http://localhost:8761" -ForegroundColor White
Write-Host ""
Write-Host "Demo accounts:" -ForegroundColor Cyan
Write-Host "  Customer: customer@rentwheels.com / Customer@12345"
Write-Host "  Admin:    admin@rentwheels.com    / Admin@12345"
Write-Host "  Staff:    staff@rentwheels.com    / Staff@12345"
