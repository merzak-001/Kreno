@echo off
title Desinstallation Kreno Auto-Ecole
echo Arret du serveur Kreno et suppression des raccourcis...
powershell -NoProfile -ExecutionPolicy Bypass -Command ^
  "Get-CimInstance Win32_Process -Filter \"Name='node.exe'\" | Where-Object { $_.CommandLine -like '*Kreno*server.js*' } | ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }; " ^
  "$desktop = [Environment]::GetFolderPath('Desktop'); " ^
  "$startup = [Environment]::GetFolderPath('Startup'); " ^
  "Remove-Item (Join-Path $desktop 'Kreno.lnk') -Force -ErrorAction SilentlyContinue; " ^
  "Remove-Item (Join-Path $startup 'Kreno Auto-Start.lnk') -Force -ErrorAction SilentlyContinue;"
echo Raccourcis supprimes. Vous pouvez supprimer le dossier %LOCALAPPDATA%\Kreno si besoin.
pause
