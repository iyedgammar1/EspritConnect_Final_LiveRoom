@echo off
cd /d "%~dp0social\frontend"
set "NPM_CMD=C:\Program Files\nodejs\npm.cmd"
if not exist "%NPM_CMD%" set "NPM_CMD=D:\download\npm.cmd"
if not exist "node_modules" (
  echo [SOCIAL FRONTEND] Installing npm dependencies...
  "%NPM_CMD%" install
)
echo [SOCIAL FRONTEND] Angular dev server on port 4201...
"%NPM_CMD%" run start -- --host 0.0.0.0 --port 4201
pause
