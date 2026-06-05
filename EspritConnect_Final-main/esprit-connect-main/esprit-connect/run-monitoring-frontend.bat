@echo off
cd /d "%~dp0esprit-connect-monitoring\frontend"
set "NPM_CMD=C:\Program Files\nodejs\npm.cmd"
if not exist "%NPM_CMD%" set "NPM_CMD=D:\download\npm.cmd"
if not exist "node_modules" (
  echo [MONITORING FRONTEND] Installing npm dependencies...
  "%NPM_CMD%" install
)
echo [MONITORING FRONTEND] Angular dev server on port 4202...
"%NPM_CMD%" run start -- --host 0.0.0.0 --port 4202
pause
