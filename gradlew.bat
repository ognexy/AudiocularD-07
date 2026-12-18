@echo off
where gradle >nul 2>nul
if %ERRORLEVEL% EQU 0 (
  gradle %*
  exit /b %ERRORLEVEL%
)
echo Gradle 8.9 is not installed. Use Android Studio or install Gradle 8.9, then rerun this file.
exit /b 1
