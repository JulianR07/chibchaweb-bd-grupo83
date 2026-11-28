-- =============================================================================
-- PROYECTO CHIBCHAWEB - 05_dcl.sql
-- Roles, usuarios y permisos mínimos (Lab Libre semana 13, actualizado).
-- Se puede ejecutar varias veces: crea los roles solo si no existen.
-- IMPORTANTE: las contraseñas son de ejemplo; cámbienlas en su equipo y en
-- application.properties. No suban contraseñas reales al repositorio.
-- =============================================================================

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'rol_lectura') THEN
        CREATE ROLE rol_lectura;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'usuario_app') THEN
        CREATE USER usuario_app WITH PASSWORD 'clave_app_chibcha2026';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'usuario_reportes') THEN
        CREATE USER usuario_reportes WITH PASSWORD 'clave_reportes_chibcha2026';
    END IF;
END
$$;

GRANT rol_lectura TO usuario_reportes;

-- Conexión y uso del esquema
DO $$
BEGIN
    EXECUTE format('GRANT CONNECT ON DATABASE %I TO usuario_app, usuario_reportes', current_database());
END
$$;
GRANT USAGE ON SCHEMA public TO usuario_app, rol_lectura;

-- -----------------------------------------------------------------------------
-- usuario_app: el que usa la API. Solo DML (sin TRUNCATE, sin DDL, sin GRANT ALL).
-- -----------------------------------------------------------------------------
-- Catálogos: la API los administra con CRUD completo
GRANT SELECT, INSERT, UPDATE, DELETE ON plan_hosting, registrador TO usuario_app;
-- Tablas operativas con CRUD
GRANT SELECT, INSERT, UPDATE, DELETE ON usuario, cliente, sitio_web, ticket TO usuario_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON empleado, empleado_rol TO usuario_app;
-- Solicitudes y cobros: la API nunca borra historia contable (sin DELETE)
GRANT SELECT, INSERT, UPDATE ON solicitud_cliente, solicitud_cobro TO usuario_app;
GRANT SELECT, INSERT          ON solicitud_accion TO usuario_app;
-- Sesiones de la página web: se crean al iniciar sesión y se borran al salir
GRANT SELECT, INSERT, DELETE  ON sesion TO usuario_app;
-- Secuencias de los SERIAL (sin USAGE el INSERT falla)
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO usuario_app;
-- Vistas
GRANT SELECT ON v_sitios_cliente, v_reporte_tickets_cliente,
                v_clientes_publico, v_cobros_por_plan_pago TO usuario_app;

-- -----------------------------------------------------------------------------
-- rol_lectura (heredado por usuario_reportes): solo vistas, nunca tablas base.
-- -----------------------------------------------------------------------------
GRANT SELECT ON v_reporte_tickets_cliente, v_cobros_por_plan_pago,
                v_clientes_publico, v_sitios_cliente TO rol_lectura;

-- -----------------------------------------------------------------------------
-- Verificación
-- -----------------------------------------------------------------------------
SELECT grantee, table_name, string_agg(privilege_type, ', ' ORDER BY privilege_type) AS privilegios
FROM   information_schema.role_table_grants
WHERE  grantee IN ('usuario_app', 'rol_lectura') AND table_schema = 'public'
GROUP  BY grantee, table_name
ORDER  BY grantee, table_name;
