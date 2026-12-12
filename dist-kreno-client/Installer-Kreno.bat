@echo off
title Installation Kreno Auto-Ecole (1-Clic)
cd /d "%~dp0"

set "INSTALL_DIR=%LOCALAPPDATA%\Kreno"

echo ==================================================
echo      Kreno Auto-Ecole - Installation 1-Clic
echo ==================================================
echo.
echo [1/3] Copie des fichiers vers %INSTALL_DIR%...
if not exist "%INSTALL_DIR%" mkdir "%INSTALL_DIR%"
robocopy "%~dp0app" "%INSTALL_DIR%\app" /E /NFL /NDL /NJH /NJS /NC /NS >nul
robocopy "%~dp0node" "%INSTALL_DIR%\node" /E /NFL /NDL /NJH /NJS /NC /NS >nul
copy /Y "%~dp0Kreno-Server.vbs" "%INSTALL_DIR%\Kreno-Server.vbs" >nul
copy /Y "%~dp0Kreno-Open.vbs" "%INSTALL_DIR%\Kreno-Open.vbs" >nul
copy /Y "%~dp0Desinstaller-Kreno.bat" "%INSTALL_DIR%\Desinstaller-Kreno.bat" >nul

echo [2/3] Creation du demarrage automatique Windows et de l'icone Bureau...
powershell -NoProfile -ExecutionPolicy Bypass -Command ^
  "$ws = New-Object -ComObject WScript.Shell; " ^
  "$dir = $env:LOCALAPPDATA + '\Kreno'; " ^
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

echo [3/3] Lancement de Kreno...
start "" wscript.exe "%INSTALL_DIR%\Kreno-Open.vbs"

echo.
echo ==================================================
echo   Installation terminee avec succes !
echo   - Icone "Kreno" ajoutee sur le Bureau.
echo   - Demarrage automatique active apres redemarrage.
echo   - APK Android inclus : Kreno-Android.apk
echo ==================================================
pause
