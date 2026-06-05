@echo off
REM Kills processes listening on all project ports.
echo Stopping all services on ports 3306, 8081, 8082, 8083, 8088, 8089, 8090, 4200, 4201, 4202, 4203, 4204, 4205...

powershell -NoProfile -Command "@(3306,8081,8082,8083,8088,8089,8090,4200,4201,4202,4203,4204,4205) | ForEach-Object { $p = (Get-NetTCPConnection -State Listen -LocalPort $_ -ErrorAction SilentlyContinue).OwningProcess; if ($p) { try { Stop-Process -Id $p -Force -ErrorAction Stop; Write-Host ('Killed PID ' + $p + ' on port ' + $_) } catch { Write-Host ('Could not kill PID ' + $p + ' on port ' + $_ + ' - ' + $_.Exception.Message) } } }"

echo Done.
pause
