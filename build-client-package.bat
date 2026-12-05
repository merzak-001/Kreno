@echo off
title Creation du package client Kreno
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0build-client-package.ps1"
pause
