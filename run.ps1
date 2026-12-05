# PowerShell Runner for Zombie Survival Game
$ErrorActionPreference = "Stop"
Set-Location -Path $PSScriptRoot

Write-Host "========================================================" -ForegroundColor Cyan
Write-Host "  ZOMBIE OUTBREAK: TACTICAL SURVIVAL [DSA & AI ENGINE]  " -ForegroundColor Green
Write-Host "========================================================" -ForegroundColor Cyan

$java = "C:\Program Files\Microsoft\jdk-17.0.15.6-hotspot\bin\java.exe"
if (-not (Test-Path $java)) { $java = "java" }

$javac = "C:\Program Files\Microsoft\jdk-17.0.15.6-hotspot\bin\javac.exe"
if (-not (Test-Path $javac)) { $javac = "javac" }

$jfx = "C:\Users\DELL\.m2\repository\org\openjfx"
$cp = "bin;$jfx\javafx-base\17.0.8\javafx-base-17.0.8.jar;$jfx\javafx-base\17.0.8\javafx-base-17.0.8-win.jar;$jfx\javafx-graphics\17.0.8\javafx-graphics-17.0.8.jar;$jfx\javafx-graphics\17.0.8\javafx-graphics-17.0.8-win.jar;$jfx\javafx-controls\17.0.8\javafx-controls-17.0.8.jar;$jfx\javafx-controls\17.0.8\javafx-controls-17.0.8-win.jar"

if (-not (Test-Path "bin")) {
    Write-Host "[INFO] Compiling game sources..." -ForegroundColor Yellow
    New-Item -ItemType Directory -Force -Path "bin" | Out-Null
    $sources = Get-ChildItem -Path "src\main\java" -Filter "*.java" -Recurse | Select-Object -ExpandProperty FullName
    & $javac -cp $cp -d "bin" $sources
}

Write-Host "[INFO] Launching game..." -ForegroundColor Green
& $java -cp $cp com.zombiesurvival.Launcher

