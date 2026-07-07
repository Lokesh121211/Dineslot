@echo off
echo Starting DineSlot Backend...

cd /d "%~dp0"

if not exist out mkdir out

echo Compiling backend...
javac -cp "lib/*" -d out src\DineSlotServer.java

if errorlevel 1 (
    echo Compilation failed. Please fix errors.
    pause
    exit /b
)

echo Backend running at http://localhost:8080
java -cp "out;lib/*" DineSlotServer

pause