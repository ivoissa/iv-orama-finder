@echo off
cd /d "%~dp0"
java -jar finder-desktop.jar
if errorlevel 1 pause
