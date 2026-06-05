@echo off
if exist "D:\download\jdk-17.0.12_windows-x64_bin\jdk-17.0.12\bin\java.exe" set "JAVA_HOME=D:\download\jdk-17.0.12_windows-x64_bin\jdk-17.0.12"
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"
cd /d "%~dp0events\backend"
echo [EVENTS BACKEND] Spring Boot on port 8088...
call "%~dp0resources\backend\mvnw.cmd" -f "%~dp0events\backend\pom.xml" spring-boot:run
pause
