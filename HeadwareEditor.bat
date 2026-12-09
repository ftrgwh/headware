@echo off
setlocal
cd /d "%~dp0"

set "PY="
where python >nul 2>nul
if not errorlevel 1 set "PY=python"
if not defined PY (
    where py >nul 2>nul
    if not errorlevel 1 set "PY=py -3"
)
if not defined PY (
    echo Python 3 is required to run the external editor.
    pause
    exit /b 1
)

%PY% "%~dp0tools\editor_preview.py" --offline
if errorlevel 1 pause
