-- =============================================================================
-- PROYECTO CHIBCHAWEB - 01_ddl.sql
-- Universidad Distrital Francisco José de Caldas - Bases de Datos - Grupo 83
-- Creación del esquema completo (12 tablas) con restricciones explícitas.
-- Se ejecuta sobre una base de datos vacía (o la limpia si ya existía).
-- Motor: PostgreSQL 14+
-- =============================================================================

-- pgcrypto: hash de contraseñas (crypt/gen_salt) y cifrado de tarjetas
-- (pgp_sym_encrypt). Es una extensión "trusted": el dueño de la BD puede crearla.
CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- 1. LIMPIEZA EN ORDEN INVERSO DE DEPENDENCIA ---------------------------------
DROP TABLE IF EXISTS sesion            CASCADE;
DROP TABLE IF EXISTS ticket            CASCADE;
DROP TABLE IF EXISTS solicitud_cobro   CASCADE;
DROP TABLE IF EXISTS solicitud_accion  CASCADE;
DROP TABLE IF EXISTS sitio_web         CASCADE;
DROP TABLE IF EXISTS solicitud_cliente CASCADE;
DROP TABLE IF EXISTS registrador       CASCADE;
DROP TABLE IF EXISTS plan_hosting      CASCADE;
DROP TABLE IF EXISTS cliente           CASCADE;
DROP TABLE IF EXISTS empleado_rol      CASCADE;
DROP TABLE IF EXISTS empleado          CASCADE;
DROP TABLE IF EXISTS usuario           CASCADE;

-- 2. TABLAS -------------------------------------------------------------------

-- TABLA 1: usuario — cuenta de acceso de cualquier persona (cliente o empleado)
CREATE TABLE usuario (
    id_usuario        SERIAL       CONSTRAINT pk_usuario PRIMARY KEY,
    contrasena        VARCHAR(255) NOT NULL
                      CONSTRAINT chk_usr_pass CHECK (char_length(contrasena) >= 8),
    correo            VARCHAR(255) NOT NULL
                      CONSTRAINT uq_usr_correo UNIQUE
                      CONSTRAINT chk_usr_correo CHECK (correo ~* '^[^@\s]+@[^@\s]+\.[a-z]{2,}$'),
    nombres           VARCHAR(100) NOT NULL,
    apellidos         VARCHAR(100) NOT NULL,
    telefono          VARCHAR(20)  NOT NULL,
    intentos_fallidos INT          NOT NULL DEFAULT 0
                      CONSTRAINT chk_usr_intentos CHECK (intentos_fallidos BETWEEN 0 AND 3),
    bloqueado         BOOLEAN      NOT NULL DEFAULT FALSE,
    fecha_registro    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- TABLA 2: empleado — perfil laboral (1:1 con usuario)
CREATE TABLE empleado (
    id_empleado SERIAL      CONSTRAINT pk_empleado PRIMARY KEY,
    id_usuario  INT         NOT NULL CONSTRAINT uq_emp_usuario UNIQUE,
    cedula      VARCHAR(20) NOT NULL CONSTRAINT uq_emp_cedula UNIQUE,
    edad        INT         NOT NULL CONSTRAINT chk_emp_edad CHECK (edad BETWEEN 18 AND 100),
    CONSTRAINT fk_emp_usuario FOREIGN KEY (id_usuario)
        REFERENCES usuario(id_usuario) ON DELETE RESTRICT ON UPDATE CASCADE
);

-- TABLA 3: empleado_rol — atributo multivaluado (roles del empleado)
CREATE TABLE empleado_rol (
    id_empleado  INT         NOT NULL,
    rol_asignado VARCHAR(50) NOT NULL,
    CONSTRAINT pk_empleado_rol PRIMARY KEY (id_empleado, rol_asignado),
    CONSTRAINT chk_emp_rol CHECK (rol_asignado IN
        ('Distribuidor', 'Empleado', 'Servicio Técnico', 'Contador',
         'Gestionador de Clientes', 'Gestionador de Empleados',
         'Gestionador de Usuarios', 'Administrador')),
    CONSTRAINT fk_emprol_empleado FOREIGN KEY (id_empleado)
        REFERENCES empleado(id_empleado) ON DELETE CASCADE ON UPDATE CASCADE
);

-- TABLA 4: cliente — perfil comercial (1:1 con usuario). La tarjeta va cifrada.
CREATE TABLE cliente (
    id_cliente         SERIAL       CONSTRAINT pk_cliente PRIMARY KEY,
    id_usuario         INT          NOT NULL CONSTRAINT uq_cli_usuario UNIQUE,
    pais_nacimiento    VARCHAR(100) NOT NULL,
    direccion          VARCHAR(255) NOT NULL,
    tarjeta_credito    VARCHAR(255) NOT NULL,   -- pgp_sym_encrypt en base64 (RNF-03)
    tarjeta_ultimos4   CHAR(4)      NOT NULL
                       CONSTRAINT chk_cli_ultimos4 CHECK (tarjeta_ultimos4 ~ '^[0-9]{4}$'),
    tarjeta_expiracion DATE         NOT NULL,
    franquicia_tarjeta VARCHAR(20)  NOT NULL
                       CONSTRAINT chk_cli_franquicia CHECK
                       (franquicia_tarjeta IN ('VISA', 'MASTERCARD', 'DINERS')),
    CONSTRAINT fk_cli_usuario FOREIGN KEY (id_usuario)
        REFERENCES usuario(id_usuario) ON DELETE RESTRICT ON UPDATE CASCADE
);

-- TABLA 5: plan_hosting — catálogo de paquetes (precio mensual)
CREATE TABLE plan_hosting (
    num_plan    INT           CONSTRAINT pk_plan_hosting PRIMARY KEY,
    nombre      VARCHAR(100)  NOT NULL
                CONSTRAINT uq_plan_nombre UNIQUE
                CONSTRAINT chk_plan_nombre CHECK
                (nombre IN ('Chibcha-Platino', 'Chibcha-Plata', 'Chibcha-Oro')),
    descripcion TEXT,
    precio      NUMERIC(10,2) NOT NULL CONSTRAINT chk_plan_precio CHECK (precio > 0)
);

-- TABLA 6: registrador — registradores de dominio externos (RF-12, P8)
CREATE TABLE registrador (
    id_registrador SERIAL       CONSTRAINT pk_registrador PRIMARY KEY,
    nombre         VARCHAR(100) NOT NULL CONSTRAINT uq_reg_nombre UNIQUE,
    url_api        VARCHAR(255) NOT NULL
                   CONSTRAINT chk_reg_url CHECK (url_api ~* '^https?://'),
    activo         BOOLEAN      NOT NULL DEFAULT TRUE
);

-- TABLA 7: solicitud_cliente — solicitud de hosting o de dominio
CREATE TABLE solicitud_cliente (
    num_referencia  SERIAL       CONSTRAINT pk_solicitud_cliente PRIMARY KEY,
    id_cliente      INT          NOT NULL,
    tipo            VARCHAR(10)  NOT NULL
                    CONSTRAINT chk_sol_tipo CHECK (tipo IN ('HOSTING', 'DOMINIO')),
    num_plan        INT,                     -- solo para HOSTING
    dominio         VARCHAR(255),            -- solo para DOMINIO
    estado          VARCHAR(20)  NOT NULL DEFAULT 'PENDIENTE'
                    CONSTRAINT chk_sol_estado CHECK
                    (estado IN ('PENDIENTE', 'VALIDADA', 'ENVIADA', 'RECHAZADA')),
    id_registrador  INT,                     -- se llena al enviar (RF-12)
    fecha_solicitud TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_envio     TIMESTAMP,
    CONSTRAINT chk_sol_datos_tipo CHECK (
        (tipo = 'HOSTING' AND num_plan IS NOT NULL AND dominio IS NULL) OR
        (tipo = 'DOMINIO' AND dominio IS NOT NULL AND num_plan IS NULL)),
    CONSTRAINT chk_sol_dominio_formato CHECK
        (dominio IS NULL OR dominio ~ '^[a-z0-9]([a-z0-9-]*[a-z0-9])?(\.[a-z]{2,})+$'),
    CONSTRAINT chk_sol_envio CHECK
        (estado <> 'ENVIADA' OR (id_registrador IS NOT NULL AND fecha_envio IS NOT NULL)),
    CONSTRAINT fk_sol_cliente FOREIGN KEY (id_cliente)
        REFERENCES cliente(id_cliente) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_sol_plan FOREIGN KEY (num_plan)
        REFERENCES plan_hosting(num_plan) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_sol_registrador FOREIGN KEY (id_registrador)
        REFERENCES registrador(id_registrador) ON DELETE RESTRICT ON UPDATE CASCADE
);

-- RN-13: un mismo dominio no puede tener dos solicitudes activas a la vez.
-- Índice único PARCIAL: solo aplica a las filas PENDIENTE o VALIDADA.
CREATE UNIQUE INDEX uq_sol_dominio_activo
    ON solicitud_cliente (dominio)
    WHERE estado IN ('PENDIENTE', 'VALIDADA');

-- TABLA 8: sitio_web — sitio hospedado de un cliente
CREATE TABLE sitio_web (
    id_sitio       SERIAL       CONSTRAINT pk_sitio_web PRIMARY KEY,
    id_cliente     INT          NOT NULL,
    url            VARCHAR(255) NOT NULL CONSTRAINT uq_sitio_url UNIQUE,
    plataforma     VARCHAR(20)  NOT NULL
                   CONSTRAINT chk_sitio_plat CHECK (plataforma IN ('Windows', 'Unix')),
    plan_pago      VARCHAR(20)  NOT NULL
                   CONSTRAINT chk_sitio_pago CHECK
                   (plan_pago IN ('mensual', 'trimestral', 'semestral', 'anual')),
    num_plan       INT          NOT NULL,
    num_referencia INT          CONSTRAINT uq_sitio_solicitud UNIQUE,  -- solicitud que lo originó
    fecha_alta     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_sitio_cliente FOREIGN KEY (id_cliente)
        REFERENCES cliente(id_cliente) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_sitio_plan FOREIGN KEY (num_plan)
        REFERENCES plan_hosting(num_plan) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_sitio_solicitud FOREIGN KEY (num_referencia)
        REFERENCES solicitud_cliente(num_referencia) ON DELETE SET NULL ON UPDATE CASCADE
);

-- TABLA 9: solicitud_accion — atributo multivaluado: bitácora de acciones
CREATE TABLE solicitud_accion (
    num_referencia INT          NOT NULL,
    accion         VARCHAR(50)  NOT NULL,
    fecha_accion   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_solicitud_accion PRIMARY KEY (num_referencia, accion),
    CONSTRAINT chk_solacc_accion CHECK (accion IN
        ('Hosting', 'Registro', 'Transferencia', 'Validación', 'Envío al registrador',
         'Rechazo del registrador')),
    CONSTRAINT fk_solaccion_solicitud FOREIGN KEY (num_referencia)
        REFERENCES solicitud_cliente(num_referencia) ON DELETE CASCADE ON UPDATE CASCADE
);

-- TABLA 10: solicitud_cobro — cobro 1:1 de una solicitud
CREATE TABLE solicitud_cobro (
    num_solicitud  SERIAL        CONSTRAINT pk_solicitud_cobro PRIMARY KEY,
    num_referencia INT           NOT NULL CONSTRAINT uq_cobro_ref UNIQUE,
    estado         VARCHAR(20)   NOT NULL DEFAULT 'PENDIENTE'
                   CONSTRAINT chk_cobro_estado CHECK
                   (estado IN ('PENDIENTE', 'PAGADO', 'RECHAZADO')),
    monto          NUMERIC(12,2) NOT NULL CONSTRAINT chk_cobro_monto CHECK (monto > 0),
    fecha_creacion TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_pago     TIMESTAMP,
    CONSTRAINT chk_cobro_pago CHECK ((estado = 'PAGADO') = (fecha_pago IS NOT NULL)),
    CONSTRAINT fk_cobro_solicitud FOREIGN KEY (num_referencia)
        REFERENCES solicitud_cliente(num_referencia) ON DELETE RESTRICT ON UPDATE CASCADE
);

-- TABLA 11: ticket — reportes de soporte técnico
CREATE TABLE ticket (
    id_ticket      SERIAL       CONSTRAINT pk_ticket PRIMARY KEY,
    id_sitio       INT          NOT NULL,
    id_tecnico     INT,                      -- empleado que lo atendió
    estado         VARCHAR(20)  NOT NULL DEFAULT 'Abierto'
                   CONSTRAINT chk_ticket_estado CHECK
                   (estado IN ('Abierto', 'En progreso', 'Cerrado')),
    prioridad      INT          NOT NULL DEFAULT 1
                   CONSTRAINT chk_ticket_nivel CHECK (prioridad IN (1, 2, 3)),
    titulo         VARCHAR(255) NOT NULL,
    descripcion    TEXT         NOT NULL,
    observaciones  TEXT,
    fecha_creacion TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_cierre   TIMESTAMP,
    CONSTRAINT chk_ticket_cierre CHECK ((estado = 'Cerrado') = (fecha_cierre IS NOT NULL)),
    CONSTRAINT chk_ticket_fechas CHECK (fecha_cierre IS NULL OR fecha_cierre >= fecha_creacion),
    CONSTRAINT fk_ticket_sitio FOREIGN KEY (id_sitio)
        REFERENCES sitio_web(id_sitio) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_ticket_tecnico FOREIGN KEY (id_tecnico)
        REFERENCES empleado(id_empleado) ON DELETE SET NULL ON UPDATE CASCADE
);

-- TABLA 12: sesion — sesiones de inicio de sesión (token que envía la página web)
CREATE TABLE sesion (
    token         UUID      CONSTRAINT pk_sesion PRIMARY KEY DEFAULT gen_random_uuid(),
    id_usuario    INT       NOT NULL,
    fecha_inicio  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_expira  TIMESTAMP NOT NULL DEFAULT (CURRENT_TIMESTAMP + INTERVAL '8 hours'),
    CONSTRAINT chk_sesion_fechas CHECK (fecha_expira > fecha_inicio),
    CONSTRAINT fk_sesion_usuario FOREIGN KEY (id_usuario)
        REFERENCES usuario(id_usuario) ON DELETE CASCADE ON UPDATE CASCADE
);

-- 3. ÍNDICES DE APOYO A LAS FK MÁS CONSULTADAS ----------------------------------
CREATE INDEX idx_sitio_cliente   ON sitio_web (id_cliente);
CREATE INDEX idx_sol_cliente     ON solicitud_cliente (id_cliente);
CREATE INDEX idx_ticket_sitio    ON ticket (id_sitio);
CREATE INDEX idx_cobro_estado    ON solicitud_cobro (estado);
CREATE INDEX idx_sesion_usuario  ON sesion (id_usuario);
