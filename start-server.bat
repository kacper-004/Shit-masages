@echo off
chcp 65001 >nul
title Vmeseges Serwer
cd /d "%~dp0"

set "NODE_EXE="
for /f "delims=" %%i in ('where node 2^>nul') do (
  if not defined NODE_EXE set "NODE_EXE=%%i"
)
if not defined NODE_EXE (
  for /d %%d in ("%APPDATA%\fnm\node-versions\*") do (
    if not defined NODE_EXE if exist "%%d\installation\node.exe" set "NODE_EXE=%%d\installation\node.exe"
  )
)
if not defined NODE_EXE if exist "%ProgramFiles%\nodejs\node.exe" set "NODE_EXE=%ProgramFiles%\nodejs\node.exe"
if not defined NODE_EXE (
  echo Nie znaleziono Node.js. Zainstaluj Node 18+ z https://nodejs.org
  pause
  exit /b 1
)

"%NODE_EXE%" "server\blisko-server.js" %*
echo.
echo Serwer zostal zatrzymany.
pause
