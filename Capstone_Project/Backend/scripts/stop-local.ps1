# Stops RentWheels local dev processes listening on project ports
$Ports = 5173, 8080, 8081, 8082, 8083, 8084, 8085, 8086, 8087, 8088, 8089, 8761
foreach ($port in $Ports) {
    $conns = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue
    foreach ($c in $conns) {
        Write-Host "Stopping PID $($c.OwningProcess) on port $port" -ForegroundColor Yellow
        Stop-Process -Id $c.OwningProcess -Force -ErrorAction SilentlyContinue
    }
}
Write-Host "RentWheels local ports cleared." -ForegroundColor Green
