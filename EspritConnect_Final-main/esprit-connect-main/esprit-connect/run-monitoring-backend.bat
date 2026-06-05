@echo off
if exist "D:\download\jdk-17.0.12_windows-x64_bin\jdk-17.0.12\bin\java.exe" set "JAVA_HOME=D:\download\jdk-17.0.12_windows-x64_bin\jdk-17.0.12"
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"
cd /d "%~dp0esprit-connect-monitoring\backend"
echo [MONITORING BACKEND] Spring Boot on port 8083...
call "%~dp0resources\backend\mvnw.cmd" -f "%~dp0esprit-connect-monitoring\backend\pom.xml" spring-boot:run
pause
