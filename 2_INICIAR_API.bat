@echo off
REM ==========================================================================
REM  ChibchaWeb - Inicia la API Spring Boot. Doble clic para ejecutar.
REM  Deje esta ventana ABIERTA mientras usa el programa; cerrarla apaga la API.
REM  Interfaz: http://localhost:8080
REM  Si no tiene Maven instalado, la primera vez lo descarga en la carpeta tools.
REM ==========================================================================
chcp 65001 >nul
setlocal EnableDelayedExpansion
cd /d "%~dp0"
title ChibchaWeb - API (no cerrar)

echo.
echo === 1/3 Verificando Java ===
where java >nul 2>nul
if errorlevel 1 goto :sin_java
java -version

echo.
echo === 2/3 Buscando Maven ===
set "MVN="
where mvn >nul 2>nul && set "MVN=mvn"
if not defined MVN if exist "tools\apache-maven-3.9.9\bin\mvn.cmd" set "MVN=%CD%\tools\apache-maven-3.9.9\bin\mvn.cmd"
if not defined MVN call :descargar_maven
if not defined MVN goto :error
echo Usando: !MVN!

echo.
echo === 3/3 Iniciando la API (la primera vez descarga dependencias, puede tardar) ===
echo Cuando aparezca "Started ChibchaWebApplication" abra http://localhost:8080
echo.
start "" /b cmd /c "timeout /t 40 /nobreak >nul & start http://localhost:8080"
cd api
call "!MVN!" spring-boot:run
echo.
echo La API se detuvo.
pause
exit /b 0

:descargar_maven
echo Maven no esta instalado: descargandolo en la carpeta tools (solo la primera vez)...
if not exist tools mkdir tools
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; [Net.ServicePointManager]::SecurityProtocol='Tls12'; Invoke-WebRequest 'https://archive.apache.org/dist/maven/maven-3/3.9.9/binaries/apache-maven-3.9.9-bin.zip' -OutFile 'tools\maven.zip'; Expand-Archive 'tools\maven.zip' 'tools' -Force; Remove-Item 'tools\maven.zip'"
if exist "tools\apache-maven-3.9.9\bin\mvn.cmd" set "MVN=%CD%\tools\apache-maven-3.9.9\bin\mvn.cmd"
exit /b 0

:sin_java
echo.
echo No se encontro Java. Instale el JDK 17 o 21 (Temurin) desde https://adoptium.net
echo y marque la opcion "Set JAVA_HOME" / "Add to PATH" durante la instalacion.
start https://adoptium.net/temurin/releases/?version=21
pause
exit /b 1

:error
echo.
echo *** No se pudo obtener Maven. Revise su conexion a internet. ***
pause
exit /b 1
