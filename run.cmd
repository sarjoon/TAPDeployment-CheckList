@echo off
setlocal
cd /d "%~dp0"
set "TAP_JAVA=java"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "TAP_JAVA=%JAVA_HOME%\bin\java.exe"
for /d %%J in ("%~dp0tools\jdk21\*") do if exist "%%~fJ\bin\java.exe" set "TAP_JAVA=%%~fJ\bin\java.exe"
set "TAP_JAR=dist\tap-deployment-checklist-v2.jar"
if not exist "%TAP_JAR%" set "TAP_JAR=backend\target\tap-deployment-checklist.jar"
if not exist "%TAP_JAR%" (
  echo Application JAR not found. Run build.cmd first.
  exit /b 1
)
set "TAP_PORT=8080"
if not "%~1"=="" set "TAP_PORT=%~1"
echo Open http://localhost:%TAP_PORT%
echo Keep this window open. Press Ctrl+C to stop the application.
"%TAP_JAVA%" -jar "%TAP_JAR%" "--server.port=%TAP_PORT%"
exit /b %ERRORLEVEL%