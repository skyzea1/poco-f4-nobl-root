@echo off
REM RootMyPoco one-click launcher (Windows)
cd /d "%~dp0"
where python >nul 2>nul
if %errorlevel%==0 (
    python rootmypoco.py
) else (
    py -3 rootmypoco.py 2>nul
    if %errorlevel%==0 exit /b 0
    echo Python 3 not found. Install from https://www.python.org/downloads/ then re-run.
    pause
)
