@echo off
REM Red Patrimonial - Levanta los 5 microservicios SIN Docker (Windows).
REM Requisitos: JDK 17+ y MySQL 8 corriendo en localhost:3306 (ver README).
REM Cada servicio se abre en su propia ventana; cierra la ventana para detenerlo.
cd /d "%~dp0"

echo ==^> Compilando los microservicios (sin pruebas)...
call gradlew.bat bootJar -x test --quiet
if errorlevel 1 (
  echo Error al compilar. Revisa los mensajes de arriba.
  pause
  exit /b 1
)

for %%s in (ms-usuarios ms-nodos ms-eventos ms-rutas ms-avisos) do (
  start "%%s" cmd /k java -jar %%s\build\libs\%%s.jar
  echo     %%s iniciado
)

echo.
echo ==^> Listo. Swagger: http://localhost:8081/swagger-ui.html ... http://localhost:8085/swagger-ui.html
echo     (los servicios tardan unos segundos en quedar disponibles)
pause
