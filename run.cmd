@echo off
setlocal
cd /d "%~dp0"
set "TAP_JAVA=java"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "TAP_JAVA=%JAVA_HOME%\bin\java.exe"
for /d %%J in ("%~dp0tools\jdk21\*") do if exist "%%~fJ\bin\java.exe" set "TAP_JAVA=%%~fJ\bin\java.exe"
set "TAP_JAR=dist\tap-deployment-checklist-history.jar"
if not exist "%TAP_JAR%" set "TAP_JAR=backend\target\tap-deployment-checklist.jar"
if not exist "%TAP_JAR%" (
  echo Application JAR not found. Run build.cmd first.
  exit /b 1
)
set "TAP_PORT=8080"
if not "%~1"=="" set "TAP_PORT=%~1"
rem Use a persistent folder beside the project, while preserving existing local data.
if not defined TAP_STORAGE_DIR set "TAP_STORAGE_DIR=%~dp0..\TAPChecklistStorage"
if not defined TAP_DATA_DIR (
  if exist "%~dp0data\tap-checklist.mv.db" (
    set "TAP_DATA_DIR=%~dp0data"
  ) else (
    set "TAP_DATA_DIR=%TAP_STORAGE_DIR%\database"
  )
)
if not defined TAP_REPORT_DIR set "TAP_REPORT_DIR=%TAP_STORAGE_DIR%\reports"
echo Database folder: %TAP_DATA_DIR%
echo PDF folder: %TAP_REPORT_DIR%
echo Open http://localhost:%TAP_PORT%
echo Keep this window open. Press Ctrl+C to stop the application.
"%TAP_JAVA%" -jar "%TAP_JAR%" "--server.port=%TAP_PORT%"
exit /b %ERRORLEVEL%