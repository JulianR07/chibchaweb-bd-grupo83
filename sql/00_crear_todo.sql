-- =============================================================================
-- PROYECTO CHIBCHAWEB - 00_crear_todo.sql
-- Ejecuta todos los scripts en orden desde psql, parado en la carpeta /sql:
--   psql -U postgres -d chibchaweb -f 00_crear_todo.sql
-- En pgAdmin: abrir y ejecutar los archivos 01 a 05 en orden en el Query Tool.
-- =============================================================================
\set ON_ERROR_STOP on
\encoding UTF8
\i 01_ddl.sql
\i 02_funciones_triggers.sql
\i 03_vistas.sql
\i 04_datos_prueba.sql
\i 05_dcl.sql
