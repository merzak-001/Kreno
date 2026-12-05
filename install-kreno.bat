@echo off
title Installation Kreno Auto-Ecole
cd /d "%~dp0"

echo ==================================================
echo    Kreno Auto-Ecole - Installation 1-Clic PC
echo ==================================================
echo.

where node >nul 2>nul
if %errorlevel% neq 0 (
    echo [ERREUR] Node.js n'est pas installe sur ce PC.
    echo Telechargez Node.js LTS depuis https://nodejs.org puis relancez ce script.
    pause
    exit /b 1
)

if not exist ".env.local" (
    echo [ATTENTION] Le fichier .env.local est manquant dans ce dossier.
    echo Copiez .env.local ici avant d'utiliser la synchronisation Supabase.
    pause
)

echo [1/4] Installation des dependances...
call npm install
if %errorlevel% neq 0 (
    echo [ERREUR] npm install a echoue.
    pause
    exit /b 1
)

echo.
echo [2/4] Compilation de l'application (production)...
call npm run build
if %errorlevel% neq 0 (
    echo [ERREUR] npm run build a echoue.
    pause
    exit /b 1
)

echo.
echo [3/4] Creation du demarrage automatique Windows et du raccourci Bureau...
powershell -NoProfile -ExecutionPolicy Bypass -Command ^
  "$ws = New-Object -ComObject WScript.Shell; " ^
  "$dir = (Get-Location).Path; " ^
  "$desktop = [Environment]::GetFolderPath('Desktop'); " ^
  "$startup = [Environment]::GetFolderPath('Startup'); " ^
  "$sc1 = $ws.CreateShortcut((Join-Path $desktop 'Kreno.lnk')); " ^
  "$sc1.TargetPath = 'wscript.exe'; " ^
  "$sc1.Arguments = '\"' + (Join-Path $dir 'Kreno-Open.vbs') + '\"'; " ^
  "$sc1.WorkingDirectory = $dir; " ^
  "$sc1.IconLocation = 'shell32.dll,21'; " ^
  "$sc1.Save(); " ^
  "$sc2 = $ws.CreateShortcut((Join-Path $startup 'Kreno Auto-Start.lnk')); " ^
  "$sc2.TargetPath = 'wscript.exe'; " ^
  "$sc2.Arguments = '\"' + (Join-Path $dir 'Kreno-Server.vbs') + '\"'; " ^
  "$sc2.WorkingDirectory = $dir; " ^
  "$sc2.Save();"

echo.
echo [4/4] Lancement de Kreno...
start "" wscript.exe "%~dp0Kreno-Open.vbs"

echo.
echo Installation terminee ! Vous pouvez maintenant ouvrir Kreno depuis l'icone sur le Bureau.
pause
