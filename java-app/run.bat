@echo off
setlocal
cd /d "%~dp0" || goto fail
if not exist votes.txt copy /y votes.sample.txt votes.txt >nul
if not exist bin mkdir bin
javac --release 17 -encoding UTF-8 -d bin src\*.java
if errorlevel 1 goto fail
java -cp bin Main
if errorlevel 1 goto fail
exit /b 0
:fail
echo Check that JDK 17 or newer is installed and available on PATH.
pause
exit /b 1
