@echo off
REM ============================================================
REM  Credentials are stored in auth-credentials.env (auto-created on first run)
REM  To reset credentials: delete auth-credentials.env and re-run this script
REM ============================================================

set CONFIG_FILE=%~dp0auth-credentials.env

REM --- Load saved credentials if the config file exists ---
if exist "%CONFIG_FILE%" (
    for /f "usebackq tokens=1,* delims==" %%A in ("%CONFIG_FILE%") do (
        set %%A=%%B
    )
    goto :start
)

REM --- First run: prompt user for credentials ---
echo.
echo  ============================================================
echo   Esprit Connect — First-time setup
echo  ============================================================
echo.
set /p SMTP_USERNAME= Gmail address (sender):
set /p SMTP_PASSWORD= Gmail App Password (16 chars, no spaces):
set /p LINKEDIN_CLIENT_ID= LinkedIn Client ID (optional):
set /p LINKEDIN_CLIENT_SECRET= LinkedIn Client Secret (optional):
echo.

REM --- Save credentials for future runs ---
(
    echo SMTP_USERNAME=%SMTP_USERNAME%
    echo SMTP_PASSWORD=%SMTP_PASSWORD%
    echo LINKEDIN_CLIENT_ID=%LINKEDIN_CLIENT_ID%
    echo LINKEDIN_CLIENT_SECRET=%LINKEDIN_CLIENT_SECRET%
) > "%CONFIG_FILE%"
echo  Credentials saved to auth-credentials.env
echo  (delete that file to re-enter credentials)
echo.

:start
REM --- Fixed settings ---
set MAIL_ENABLED=true
set FRONTEND_URL=http://localhost:4200
if exist "D:\download\jdk-17.0.12_windows-x64_bin\jdk-17.0.12\bin\java.exe" set "JAVA_HOME=D:\download\jdk-17.0.12_windows-x64_bin\jdk-17.0.12"
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"

cd /d "%~dp0auth\backend"
echo [AUTH BACKEND] Spring Boot on port 8081...
call "%~dp0resources\backend\mvnw.cmd" -f "%~dp0auth\backend\pom.xml" spring-boot:run
pause
