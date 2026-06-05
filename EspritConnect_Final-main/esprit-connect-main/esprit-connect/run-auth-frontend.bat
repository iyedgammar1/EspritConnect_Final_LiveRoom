@echo off
set AUTH_SRC=%~dp0auth\frontend
if not exist "%AUTH_SRC%\package.json" (
  echo [AUTH FRONTEND] ERROR: source not found at:
  echo   %AUTH_SRC%
  pause
  exit /b 1
)
cd /d "%AUTH_SRC%"
set "NPM_CMD=C:\Program Files\nodejs\npm.cmd"
if not exist "%NPM_CMD%" set "NPM_CMD=D:\download\npm.cmd"
if not exist "node_modules" (
  echo [AUTH FRONTEND] Installing npm dependencies...
  "%NPM_CMD%" install
)
echo [AUTH FRONTEND] Angular dev server on port 4200...
"%NPM_CMD%" run start -- --host 0.0.0.0 --port 4200
pause
