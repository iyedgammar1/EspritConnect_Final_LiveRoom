@echo off
cd /d "%~dp0resources\frontend"
set "NPM_CMD=C:\Program Files\nodejs\npm.cmd"
if not exist "%NPM_CMD%" set "NPM_CMD=D:\download\npm.cmd"
if not exist "node_modules" (
  echo [RESOURCES FRONTEND] Installing npm dependencies...
  "%NPM_CMD%" install
)
echo [RESOURCES FRONTEND] Angular dev server on port 4203...
"%NPM_CMD%" run start -- --host 0.0.0.0 --port 4203
pause
