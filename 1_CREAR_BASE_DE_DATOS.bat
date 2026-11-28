@echo off
REM ==========================================================================
REM  ChibchaWeb - Crea (o recrea) la base de datos chibchaweb con todos los
REM  scripts de la carpeta sql. Doble clic para ejecutar.
REM  OJO: borra la base chibchaweb si ya existe y la vuelve a crear con los
REM  datos de prueba. Cierre la API antes de ejecutarlo.
REM ==========================================================================
chcp 65001 >nul
setlocal EnableDelayedExpansion
cd /d "%~dp0"
title ChibchaWeb - Crear base de datos

REM Clave del usuario postgres (cámbiela si la suya es otra)
set "PGPASSWORD=postgres"
set "PGCLIENTENCODING=UTF8"

echo.
echo === 1/3 Buscando PostgreSQL ===
set "PSQL="
for /d %%D in ("C:\Program Files\PostgreSQL\*") do if exist "%%D\bin\psql.exe" set "PSQL=%%D\bin\psql.exe"
if not defined PSQL where psql >nul 2>nul && set "PSQL=psql"
if not defined PSQL goto :sin_postgres
echo Usando: !PSQL!

echo.
echo === 2/3 Creando la base de datos chibchaweb ===
"!PSQL!" -h localhost -U postgres -d postgres -v ON_ERROR_STOP=1 -c "DROP DATABASE IF EXISTS chibchaweb WITH (FORCE);" -c "CREATE DATABASE chibchaweb ENCODING 'UTF8' TEMPLATE template0;"
if errorlevel 1 goto :error

echo.
echo === 3/3 Ejecutando los scripts 01 a 05 ===
cd sql
"!PSQL!" -h localhost -U postgres -d chibchaweb -q -f 00_crear_todo.sql
if errorlevel 1 goto :error
cd ..

echo.
echo ==========================================================
echo  LISTO: base de datos chibchaweb creada con datos de prueba
echo  Ahora ejecute 2_INICIAR_API.bat
echo ==========================================================
pause
exit /b 0

:sin_postgres
echo.
echo No se encontro PostgreSQL (psql.exe) en C:\Program Files\PostgreSQL
echo Instale PostgreSQL o agregue su carpeta bin al PATH.
pause
exit /b 1

:error
echo.
echo *** ERROR: revise el mensaje de arriba. ***
echo Si dice "password authentication failed", cambie la clave en este archivo (linea PGPASSWORD).
pause
exit /b 1
