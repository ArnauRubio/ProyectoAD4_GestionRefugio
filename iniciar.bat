@echo off
REM ==========================================================
REM  Puesta en marcha automática - Refugio de animales
REM  Uso:  iniciar.bat           (conserva los datos)
REM        iniciar.bat --reset   (borra y recarga los datos iniciales)
REM ==========================================================
chcp 65001 > nul
setlocal
cd /d "%~dp0"

set "URI=mongodb://localhost:27017/?serverSelectionTimeoutMS=2000"
set "JAR=target\Practica4_NOMBRE-1.0.jar"

echo.
echo [1/5] Comprobando Java...
where java >nul 2>nul
if errorlevel 1 (
    echo   X No se encuentra Java. Instala un JDK 17 o superior.
    goto error
)
echo   OK

echo [2/5] Comprobando MongoDB...
where mongosh >nul 2>nul
if errorlevel 1 (
    echo   X No se encuentra mongosh. Instala MongoDB Shell y añádelo al PATH.
    goto error
)
mongosh "%URI%" --quiet --eval "db.runCommand({ping:1}).ok" >nul 2>nul
if errorlevel 1 (
    echo   MongoDB no responde. Intentando arrancar el servicio...
    net start MongoDB >nul 2>nul
    timeout /t 3 /nobreak >nul
    mongosh "%URI%" --quiet --eval "db.runCommand({ping:1}).ok" >nul 2>nul
    if errorlevel 1 (
        echo   X No se ha podido arrancar MongoDB.
        echo     Arráncalo a mano o ejecuta este script como administrador.
        goto error
    )
)
echo   OK

echo [3/5] Comprobando la base de datos...
set "EXISTE=false"
for /f "usebackq delims=" %%r in (`mongosh "%URI%" --quiet --eval "db.getMongo().getDBNames().includes('refugio')"`) do set "EXISTE=%%r"
if /i "%~1"=="--reset" set "EXISTE=false"
if /i "%EXISTE%"=="true" (
    echo   La base de datos 'refugio' ya existe: se conservan los datos.
) else (
    echo   Cargando datos iniciales...
    mongosh "%URI%" --quiet scripts\init_refugio.js
    if errorlevel 1 (
        echo   X Error al ejecutar scripts\init_refugio.js
        goto error
    )
)

echo [4/5] Compilando el proyecto...
call mvnw.cmd -q package -DskipTests
if errorlevel 1 (
    echo   X Error al compilar el proyecto.
    goto error
)
echo   OK

echo [5/5] Arrancando la aplicación...
echo.
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -jar "%JAR%"
goto fin

:error
echo.
echo La puesta en marcha no se ha completado.
pause
exit /b 1

:fin
endlocal
