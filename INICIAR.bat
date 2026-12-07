@echo off
chcp 65001 >nul
cd /d "%~dp0"
echo ===================================================
echo   CloudSpend Sentinel - iniciando servicios
echo ===================================================
echo.
echo [1/3] Motor analitico (puerto 8000)...
start "Motor analitico (8000)" powershell -NoExit -ExecutionPolicy Bypass -Command "cd motor-analitico; .\.venv\Scripts\Activate.ps1; uvicorn app.main:app --port 8000"
echo [2/3] Backend (puerto 8080)...
start "Backend (8080)" powershell -NoExit -ExecutionPolicy Bypass -Command "cd backend; .\mvnw.cmd spring-boot:run"
echo [3/3] Esperando a que el servidor este listo (puede tardar un minuto)...
set /a intentos=0
:espera
timeout /t 3 /nobreak >nul
curl -s -o nul http://localhost:8080/ && goto listo
set /a intentos+=1
if %intentos% GEQ 60 goto fallo
goto espera
:listo
echo.
echo Listo. Abriendo http://localhost:8080 ...
start "" http://localhost:8080/
echo Para apagar todo, cierra las dos ventanas de PowerShell.
timeout /t 5 >nul
exit /b 0
:fallo
echo.
echo El servidor no respondio a tiempo. Revisa los mensajes de la ventana "Backend (8080)".
pause
exit /b 1
