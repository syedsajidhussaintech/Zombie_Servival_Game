@echo off
setlocal
title Zombie Survival Tactical DSA Game
cd /d "%~dp0"

echo ========================================================
echo   ZOMBIE OUTBREAK: TACTICAL SURVIVAL [DSA & AI ENGINE]
echo ========================================================
echo.

set JAVA_EXE="C:\Program Files\Microsoft\jdk-17.0.15.6-hotspot\bin\java.exe"
if not exist %JAVA_EXE% (
    set JAVA_EXE=java
)

set JAVAC_EXE="C:\Program Files\Microsoft\jdk-17.0.15.6-hotspot\bin\javac.exe"
if not exist %JAVAC_EXE% (
    set JAVAC_EXE=javac
)

set JFX_PATH=C:\Users\DELL\.m2\repository\org\openjfx
set CP=bin;%JFX_PATH%\javafx-base\17.0.8\javafx-base-17.0.8.jar;%JFX_PATH%\javafx-base\17.0.8\javafx-base-17.0.8-win.jar;%JFX_PATH%\javafx-graphics\17.0.8\javafx-graphics-17.0.8.jar;%JFX_PATH%\javafx-graphics\17.0.8\javafx-graphics-17.0.8-win.jar;%JFX_PATH%\javafx-controls\17.0.8\javafx-controls-17.0.8.jar;%JFX_PATH%\javafx-controls\17.0.8\javafx-controls-17.0.8-win.jar

if not exist "bin" (
    echo [INFO] Compiling game sources...
    mkdir bin
    %JAVAC_EXE% -cp "%CP%" -d bin src\main\java\com\zombiesurvival\*.java src\main\java\com\zombiesurvival\engine\*.java src\main\java\com\zombiesurvival\dsa\graph\*.java src\main\java\com\zombiesurvival\dsa\pathfinding\*.java src\main\java\com\zombiesurvival\dsa\collections\*.java src\main\java\com\zombiesurvival\dsa\sorting\*.java src\main\java\com\zombiesurvival\dsa\collision\*.java src\main\java\com\zombiesurvival\dsa\registry\*.java src\main\java\com\zombiesurvival\entities\*.java src\main\java\com\zombiesurvival\weapons\*.java src\main\java\com\zombiesurvival\ui\*.java
)

echo [INFO] Launching Zombie Survival Game...
%JAVA_EXE% -cp "%CP%" com.zombiesurvival.Launcher

pause

