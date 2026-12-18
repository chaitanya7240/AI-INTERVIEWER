@echo off
setlocal
cd /d "%~dp0prephire-java" || exit /b 1
if exist "%ProgramFiles%\Java\latest\jdk-21\bin\java.exe" set "JAVA_HOME=%ProgramFiles%\Java\latest\jdk-21"
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"
set "APP=target\prephire-1.0.0.jar"
set "PORT=8080"
set "SERVER_ADDRESS=127.0.0.1"
set "SERVER_PORT=8080"
set "SITE=http://127.0.0.1:8080"

powershell.exe -NoProfile -Command "try { if ((Invoke-RestMethod -Uri '%SITE%/health' -TimeoutSec 3).app -eq 'PrepHire') { exit 0 } } catch {} exit 1"
if not errorlevel 1 (
    echo PrepHire is already running at %SITE%/
    if not defined PREPHIRE_NO_BROWSER start "" "%SITE%/"
    exit /b 0
)
if not exist "%APP%" goto build
jar.exe tf "%APP%" 2>nul | findstr.exe /x /c:"org/springframework/boot/loader/launch/JarLauncher.class" >nul
if not errorlevel 1 goto run

:build
echo Preparing the executable Spring Boot application...
call mvn.cmd -o -Daether.syncContext.named.factory=rwlock-local -Daether.syncContext.named.nameMapper=static package
if errorlevel 1 call mvn.cmd package
if errorlevel 1 goto failed

:run
echo Starting PrepHire at %SITE%/ - keep this window open.
if defined PREPHIRE_NO_BROWSER (
    java.exe -Dprephire.open-browser=false -jar "%APP%"
) else (
    java.exe -jar "%APP%"
)
if not errorlevel 1 exit /b 0

:failed
echo Startup failed. Check the messages above and make sure JDK 21 and Maven are installed.
if not defined PREPHIRE_NO_BROWSER pause
exit /b 1
