@echo off
setlocal
cd /d "%~dp0"

where python >nul 2>&1
if errorlevel 1 (
  echo Python 3.10 or newer was not found on PATH.
  echo Install Python 3.10 or newer, then reopen this launcher.
  pause
  exit /b 1
)
python -c "import sys; raise SystemExit(0 if sys.version_info >= (3, 10) else 1)" >nul 2>&1
if errorlevel 1 (
  echo HealCUT needs Python 3.10 or newer.
  pause
  exit /b 1
)
where ffmpeg >nul 2>&1
if errorlevel 1 (
  echo FFmpeg was not found on PATH.
  echo Install FFmpeg, then reopen this launcher.
  pause
  exit /b 1
)

powershell -NoProfile -Command "$h=$null; try {$h=Invoke-RestMethod 'http://127.0.0.1:8765/api/health' -TimeoutSec 1} catch {}; if ($h.ok -and $h.ffmpeg_available) {exit 0} else {exit 1}"
if errorlevel 1 (
  start "HealCUT server" python "%~dp0app.py"
  timeout /t 2 /nobreak >nul
  powershell -NoProfile -Command "$h=$null; try {$h=Invoke-RestMethod 'http://127.0.0.1:8765/api/health' -TimeoutSec 2} catch {}; if ($h.ok -and $h.ffmpeg_available) {exit 0} else {exit 1}"
  if errorlevel 1 (
    echo HealCUT did not start. Check that port 8765 is available.
    pause
    exit /b 1
  )
)
start "" "http://localhost:8765"
