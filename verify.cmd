@echo off
setlocal
cd /d "%~dp0"
call mvnw.cmd -q clean verify
set EXITCODE=%ERRORLEVEL%
echo.
echo errorlevel=%EXITCODE%
if %EXITCODE% neq 0 exit /b %EXITCODE%
echo BUILD OK
exit /b 0
