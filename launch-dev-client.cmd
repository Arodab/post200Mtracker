@echo off
title RuneLite Dev Client - Post 200M XP Tracker
set "JAVA_HOME=C:\Users\T-GAMER\.jdks\jdk-11.0.31+11"
set "PATH=%JAVA_HOME%\bin;%PATH%"
cd /d "%~dp0"
call gradlew.bat run
if errorlevel 1 (
	echo.
	echo Launch failed - see errors above.
	pause
)
