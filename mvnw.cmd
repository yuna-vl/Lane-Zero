@echo off
@REM Minimal Windows Maven Wrapper script for Lane Zero.
setlocal enabledelayedexpansion

set "BASE_DIR=%~dp0"
set "PROPS_FILE=%BASE_DIR%.mvn\wrapper\maven-wrapper.properties"

if not exist "%PROPS_FILE%" (
  echo Missing %PROPS_FILE% 1>&2
  exit /b 1
)

for /f "usebackq tokens=1,* delims==" %%A in ("%PROPS_FILE%") do (
  if "%%A"=="distributionUrl" set "DIST_URL=%%B"
)

if "%DIST_URL%"=="" (
  echo distributionUrl not set in %PROPS_FILE% 1>&2
  exit /b 1
)

for %%F in ("%DIST_URL%") do set "ARCHIVE_NAME=%%~nxF"
set "DIST_NAME=%ARCHIVE_NAME:-bin.zip=%"
set "WRAPPER_HOME=%USERPROFILE%\.m2\wrapper\dists\%DIST_NAME%"
set "MVN_BIN=%WRAPPER_HOME%\%DIST_NAME%\bin\mvn.cmd"

if not exist "%MVN_BIN%" (
  if not exist "%WRAPPER_HOME%" mkdir "%WRAPPER_HOME%"
  set "TMP_ZIP=%WRAPPER_HOME%\%ARCHIVE_NAME%"
  echo Downloading %DIST_URL% ...
  powershell -NoProfile -Command "Invoke-WebRequest -Uri '%DIST_URL%' -OutFile '%TMP_ZIP%'; Expand-Archive -Path '%TMP_ZIP%' -DestinationPath '%WRAPPER_HOME%' -Force; Remove-Item '%TMP_ZIP%'"
  if errorlevel 1 exit /b 1
)

call "%MVN_BIN%" %*
