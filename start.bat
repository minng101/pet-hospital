@echo off
rem ============================================================
rem  Pet Hospital System - start script
rem  Requires: JDK 17, target\classes and target\lib built
rem ============================================================
cd /d "%~dp0"
if not exist "target\classes" (
    echo [!] target\classes not found, run deploy\build.ps1 first
    pause
    exit /b 1
)
echo Starting Pet Hospital System on http://localhost:8081 ...
java -Dfile.encoding=UTF-8 -cp "target\classes;target\lib\*" com.pet.PetHospitalApplication
pause
