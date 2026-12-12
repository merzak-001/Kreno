$ErrorActionPreference = "Stop"

$root = $PSScriptRoot
$outDir = Join-Path $root "dist-kreno-client"
$appOut = Join-Path $outDir "app"
$nodeOut = Join-Path $outDir "node"

Write-Host "=== [1/4] Building Next.js standalone production app ===" -ForegroundColor Cyan
Push-Location $root
& npm run build
if ($LASTEXITCODE -ne 0) {
    Pop-Location
    throw "npm run build failed with exit code $LASTEXITCODE"
}
Pop-Location

Write-Host "=== [2/4] Preparing dist-kreno-client folder ===" -ForegroundColor Cyan
if (Test-Path $outDir) {
    Remove-Item -Path $outDir -Recurse -Force
}
New-Item -ItemType Directory -Path $appOut -Force | Out-Null
New-Item -ItemType Directory -Path $nodeOut -Force | Out-Null

# Copy Next.js standalone bundle
$standaloneDir = Join-Path $root ".next\standalone"
if (-not (Test-Path (Join-Path $standaloneDir "server.js"))) {
    throw "Standalone server.js not found in $standaloneDir. Check output: 'standalone' in next.config.ts."
}
Copy-Item -Path (Join-Path $standaloneDir "*") -Destination $appOut -Recurse -Force

# Copy .next/static and public into standalone app
$staticSrc = Join-Path $root ".next\static"
$staticDst = Join-Path $appOut ".next\static"
if (Test-Path $staticSrc) {
    New-Item -ItemType Directory -Path $staticDst -Force | Out-Null
    Copy-Item -Path (Join-Path $staticSrc "*") -Destination $staticDst -Recurse -Force
}
$publicSrc = Join-Path $root "public"
$publicDst = Join-Path $appOut "public"
if (Test-Path $publicSrc) {
    New-Item -ItemType Directory -Path $publicDst -Force | Out-Null
    Copy-Item -Path (Join-Path $publicSrc "*") -Destination $publicDst -Recurse -Force
}

# Copy .env.local (required for Supabase sync)
$envLocal = Join-Path $root ".env.local"
if (Test-Path $envLocal) {
    Copy-Item -Path $envLocal -Destination (Join-Path $appOut ".env.local") -Force
}

# Bundle portable node.exe so client PC does NOT need Node.js installed
$nodeExe = (Get-Command node -ErrorAction Stop).Source
Copy-Item -Path $nodeExe -Destination (Join-Path $nodeOut "node.exe") -Force

# Copy Android APK if built
$apkPath = Join-Path $root "android-scanner\app\build\outputs\apk\debug\app-debug.apk"
if (Test-Path $apkPath) {
    Copy-Item -Path $apkPath -Destination (Join-Path $outDir "Kreno-Android.apk") -Force
}

# Copy Desktop Shortcut Icon (.ico)
$icoPath = Join-Path $root "public\kreno.ico"
if (Test-Path $icoPath) {
    Copy-Item -Path $icoPath -Destination (Join-Path $outDir "kreno.ico") -Force
}

Write-Host "=== [3/4] Writing silent launchers & 1-click installer ===" -ForegroundColor Cyan

$serverVbs = @'
Set fso = CreateObject("Scripting.FileSystemObject")
Set shell = CreateObject("WScript.Shell")
baseDir = fso.GetParentFolderName(WScript.ScriptFullName)
appDir = baseDir & "\app"
nodeExe = baseDir & "\node\node.exe"

Function IsServerUp()
  IsServerUp = False
  On Error Resume Next
  Set http = CreateObject("MSXML2.ServerXMLHTTP.6.0")
  http.setTimeouts 500, 500, 500, 500
  http.open "GET", "http://127.0.0.1:2000", False
  http.send
  If Err.Number = 0 Then
    Dim st
    st = http.status
    If Err.Number = 0 Then
      If st >= 200 And st < 500 Then
        IsServerUp = True
      End If
    End If
  End If
  On Error GoTo 0
End Function

If Not IsServerUp() Then
  Set env = shell.Environment("PROCESS")
  env("PORT") = "2000"
  env("HOSTNAME") = "127.0.0.1"
  env("NODE_ENV") = "production"
  shell.CurrentDirectory = appDir
  shell.Run """" & nodeExe & """ """ & appDir & "\server.js""", 0, False
End If
'@
Set-Content -Path (Join-Path $outDir "Kreno-Server.vbs") -Value $serverVbs -Encoding ASCII

$openVbs = @'
Set fso = CreateObject("Scripting.FileSystemObject")
Set shell = CreateObject("WScript.Shell")
baseDir = fso.GetParentFolderName(WScript.ScriptFullName)

shell.Run "wscript.exe """ & baseDir & "\Kreno-Server.vbs""", 0, True

Function IsServerUp()
  IsServerUp = False
  On Error Resume Next
  Set http = CreateObject("MSXML2.ServerXMLHTTP.6.0")
  http.setTimeouts 600, 600, 600, 600
  http.open "GET", "http://127.0.0.1:2000", False
  http.send
  If Err.Number = 0 Then
    Dim st
    st = http.status
    If Err.Number = 0 Then
      If st >= 200 And st < 500 Then
        IsServerUp = True
      End If
    End If
  End If
  On Error GoTo 0
End Function

For i = 1 To 20
  If IsServerUp() Then Exit For
  WScript.Sleep 500
Next

url = "http://127.0.0.1:2000"
edge1 = shell.ExpandEnvironmentStrings("%ProgramFiles(x86)%\Microsoft\Edge\Application\msedge.exe")
edge2 = shell.ExpandEnvironmentStrings("%ProgramFiles%\Microsoft\Edge\Application\msedge.exe")
chrome1 = shell.ExpandEnvironmentStrings("%ProgramFiles%\Google\Chrome\Application\chrome.exe")
chrome2 = shell.ExpandEnvironmentStrings("%ProgramFiles(x86)%\Google\Chrome\Application\chrome.exe")

If fso.FileExists(edge1) Then
  shell.Run """" & edge1 & """ --app=" & url, 1, False
ElseIf fso.FileExists(edge2) Then
  shell.Run """" & edge2 & """ --app=" & url, 1, False
ElseIf fso.FileExists(chrome1) Then
  shell.Run """" & chrome1 & """ --app=" & url, 1, False
ElseIf fso.FileExists(chrome2) Then
  shell.Run """" & chrome2 & """ --app=" & url, 1, False
Else
  shell.Run url, 1, False
End If
'@
Set-Content -Path (Join-Path $outDir "Kreno-Open.vbs") -Value $openVbs -Encoding ASCII

$installBat = @'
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
if exist "%~dp0kreno.ico" copy /Y "%~dp0kreno.ico" "%INSTALL_DIR%\kreno.ico" >nul

echo [2/3] Creation du demarrage automatique Windows et de l'icone Bureau...
powershell -NoProfile -ExecutionPolicy Bypass -Command ^
  "$ws = New-Object -ComObject WScript.Shell; " ^
  "$dir = $env:LOCALAPPDATA + '\Kreno'; " ^
  "$desktop = [Environment]::GetFolderPath('Desktop'); " ^
  "$startup = [Environment]::GetFolderPath('Startup'); " ^
  "$ico = Join-Path $dir 'kreno.ico'; " ^
  "$sc1 = $ws.CreateShortcut((Join-Path $desktop 'Kreno.lnk')); " ^
  "$sc1.TargetPath = 'wscript.exe'; " ^
  "$sc1.Arguments = '\"' + (Join-Path $dir 'Kreno-Open.vbs') + '\"'; " ^
  "$sc1.WorkingDirectory = $dir; " ^
  "$sc1.IconLocation = if (Test-Path $ico) { $ico + ',0' } else { 'shell32.dll,21' }; " ^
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
'@
Set-Content -Path (Join-Path $outDir "Installer-Kreno.bat") -Value $installBat -Encoding ASCII

$uninstallBat = @'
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
'@
Set-Content -Path (Join-Path $outDir "Desinstaller-Kreno.bat") -Value $uninstallBat -Encoding ASCII

Write-Host "=== [4/4] Package ready at: $outDir ===" -ForegroundColor Green
Get-ChildItem $outDir | Select-Object Name, Length | Format-Table -AutoSize
