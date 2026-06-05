@echo off
if exist "D:\download\jdk-17.0.12_windows-x64_bin\jdk-17.0.12\bin\java.exe" set "JAVA_HOME=D:\download\jdk-17.0.12_windows-x64_bin\jdk-17.0.12"
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"
cd /d "%~dp0jobs\backend"
echo [JOBS BACKEND] Spring Boot on port 8089...
REM -P-frontend: run the API only; the Angular UI is served by run-jobs-frontend.bat
call "%~dp0resources\backend\mvnw.cmd" -f "%~dp0jobs\backend\pom.xml" spring-boot:run -P-frontend
pause
