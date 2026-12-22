@echo off
setlocal
cd /d "%~dp0"
for /d %%J in ("%~dp0tools\jdk21\*") do if exist "%%~fJ\bin\java.exe" set "JAVA_HOME=%%~fJ"
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"
where mvn.cmd >nul 2>&1
if errorlevel 1 (
  echo Maven was not found. Install Maven and add its bin folder to PATH.
  exit /b 1
)
set "TAP_BUILD_OPTIONS="
if /i "%~1"=="--skip-frontend" set "TAP_BUILD_OPTIONS=-Dfrontend.skip=true"
if /i "%~1"=="--build-frontend" set "TAP_BUILD_OPTIONS=-Dfrontend.skip=false"
call mvn.cmd clean verify %TAP_BUILD_OPTIONS%
if errorlevel 1 (
  echo Build failed. Check the output above.
  exit /b 1
)
if not exist "dist" mkdir "dist"
copy /y "backend\target\tap-deployment-checklist.jar" "dist\tap-deployment-checklist-history.jar" >nul
if errorlevel 1 (
  echo Could not update the runnable JAR. Stop the application before rebuilding.
  exit /b 1
)
echo Built dist\tap-deployment-checklist-history.jar
exit /b 0