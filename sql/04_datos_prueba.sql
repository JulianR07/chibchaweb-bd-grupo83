-- =============================================================================
-- PROYECTO CHIBCHAWEB - 04_datos_prueba.sql
-- Datos de prueba coherentes con las reglas de negocio.
-- Contraseña de TODOS los usuarios de prueba: Chibcha2026*
--   Clientes:          laura.gomez@correo.com, kwame.mensah@correo.gh ...
--   Servicio Técnico:  camila.torres@chibchaweb.co, julian.martinez@chibchaweb.co
--   Gest. Clientes:    paula.rios@chibchaweb.co
--   RRHH + Usuarios:   ricardo.suarez@chibchaweb.co
--   Admin + Contador:  natalia.vega@chibchaweb.co
--   Contador:          andrea.leon@chibchaweb.co
-- Clave de cifrado de tarjetas: chibchaweb-clave-demo (debe coincidir con
-- chibchaweb.clave-cifrado en application.properties).
-- =============================================================================

-- USUARIOS (1-7 clientes, 8-12 empleados). La contraseña se guarda como hash bcrypt.
INSERT INTO usuario (id_usuario, contrasena, correo, nombres, apellidos, telefono, fecha_registro) VALUES
 (1,  crypt('Chibcha2026*', gen_salt('bf')), 'laura.gomez@correo.com',    'Laura',   'Gómez Ruiz',     '3104567890', CURRENT_TIMESTAMP - INTERVAL '120 days'),
 (2,  crypt('Chibcha2026*', gen_salt('bf')), 'andres.perez@correo.com',   'Andrés',  'Pérez Lozano',   '3158889900', CURRENT_TIMESTAMP - INTERVAL '110 days'),
 (3,  crypt('Chibcha2026*', gen_salt('bf')), 'mariana.rojas@correo.ec',   'Mariana', 'Rojas Vera',     '+593987654321', CURRENT_TIMESTAMP - INTERVAL '95 days'),
 (4,  crypt('Chibcha2026*', gen_salt('bf')), 'kwame.mensah@correo.gh',    'Kwame',   'Mensah',         '+233201234567', CURRENT_TIMESTAMP - INTERVAL '80 days'),
 (5,  crypt('Chibcha2026*', gen_salt('bf')), 'sofia.castillo@correo.pe',  'Sofía',   'Castillo Ramos', '+51987123456', CURRENT_TIMESTAMP - INTERVAL '70 days'),
 (6,  crypt('Chibcha2026*', gen_salt('bf')), 'diego.herrera@correo.ve',   'Diego',   'Herrera Páez',   '+584121234567', CURRENT_TIMESTAMP - INTERVAL '60 days'),
 (7,  crypt('Chibcha2026*', gen_salt('bf')), 'amara.okafor@correo.ng',    'Amara',   'Okafor',         '+2348031234567', CURRENT_TIMESTAMP - INTERVAL '10 days'),
 (8,  crypt('Chibcha2026*', gen_salt('bf')), 'camila.torres@chibchaweb.co',  'Camila',  'Torres Niño',  '3001112233', CURRENT_TIMESTAMP - INTERVAL '300 days'),
 (9,  crypt('Chibcha2026*', gen_salt('bf')), 'julian.martinez@chibchaweb.co','Julián',  'Martínez Gil', '3002223344', CURRENT_TIMESTAMP - INTERVAL '280 days'),
 (10, crypt('Chibcha2026*', gen_salt('bf')), 'paula.rios@chibchaweb.co',     'Paula',   'Ríos Mejía',   '3003334455', CURRENT_TIMESTAMP - INTERVAL '250 days'),
 (11, crypt('Chibcha2026*', gen_salt('bf')), 'ricardo.suarez@chibchaweb.co', 'Ricardo', 'Suárez Díaz',  '3004445566', CURRENT_TIMESTAMP - INTERVAL '240 days'),
 (12, crypt('Chibcha2026*', gen_salt('bf')), 'natalia.vega@chibchaweb.co',   'Natalia', 'Vega Cruz',    '3005556677', CURRENT_TIMESTAMP - INTERVAL '365 days'),
 (13, crypt('Chibcha2026*', gen_salt('bf')), 'andrea.leon@chibchaweb.co',    'Andrea',  'León Pardo',   '3006667788', CURRENT_TIMESTAMP - INTERVAL '200 days');

-- EMPLEADOS Y ROLES
INSERT INTO empleado (id_empleado, id_usuario, cedula, edad) VALUES
 (1, 8,  '1012345678', 27),
 (2, 9,  '1023456789', 31),
 (3, 10, '1034567890', 29),
 (4, 11, '1045678901', 38),
 (5, 12, '1056789012', 42),
 (6, 13, '1067801234', 34);

INSERT INTO empleado_rol (id_empleado, rol_asignado) VALUES
 (1, 'Servicio Técnico'),
 (2, 'Servicio Técnico'),
 (3, 'Gestionador de Clientes'),
 (4, 'Gestionador de Empleados'),
 (4, 'Gestionador de Usuarios'),
 (5, 'Administrador'),
 (5, 'Contador'),
 (6, 'Contador');

-- CLIENTES (tarjeta cifrada con pgp_sym_encrypt y guardada en base64)
INSERT INTO cliente (id_cliente, id_usuario, pais_nacimiento, direccion, tarjeta_credito,
                     tarjeta_ultimos4, tarjeta_expiracion, franquicia_tarjeta) VALUES
 (1, 1, 'Colombia',  'Cra 10 # 20-30, Sogamoso',      encode(pgp_sym_encrypt('4111111111111111', 'chibchaweb-clave-demo'), 'base64'), '1111', '2028-12-31', 'VISA'),
 (2, 2, 'Colombia',  'Calle 45 # 12-08, Bogotá',      encode(pgp_sym_encrypt('5500000000000004', 'chibchaweb-clave-demo'), 'base64'), '0004', '2027-06-30', 'MASTERCARD'),
 (3, 3, 'Ecuador',   'Av. Amazonas N24, Quito',       encode(pgp_sym_encrypt('36000000000008',   'chibchaweb-clave-demo'), 'base64'), '0008', '2029-03-31', 'DINERS'),
 (4, 4, 'Ghana',     'Oxford St. 12, Accra',          encode(pgp_sym_encrypt('4012888888881881', 'chibchaweb-clave-demo'), 'base64'), '1881', '2028-08-31', 'VISA'),
 (5, 5, 'Perú',      'Jr. de la Unión 450, Lima',     encode(pgp_sym_encrypt('5105105105105100', 'chibchaweb-clave-demo'), 'base64'), '5100', '2027-11-30', 'MASTERCARD'),
 (6, 6, 'Venezuela', 'Av. Libertador, Caracas',       encode(pgp_sym_encrypt('4222222222222',    'chibchaweb-clave-demo'), 'base64'), '2222', '2028-01-31', 'VISA'),
 -- Cliente con tarjeta VENCIDA: sirve para demostrar el rechazo de contratar hosting
 (7, 7, 'Nigeria',   'Broad St. 5, Lagos',            encode(pgp_sym_encrypt('5555555555554444', 'chibchaweb-clave-demo'), 'base64'), '4444', '2025-10-31', 'MASTERCARD');

-- PLANES (precio mensual en COP)
INSERT INTO plan_hosting (num_plan, nombre, descripcion, precio) VALUES
 (1, 'Chibcha-Plata',   '10 GB SSD, 1 GB RAM, 5 cuentas de correo, SSL gratis',          25000.00),
 (2, 'Chibcha-Oro',     '50 GB SSD, 4 GB RAM, 25 cuentas de correo, SSL y respaldo diario', 45000.00),
 (3, 'Chibcha-Platino', '200 GB SSD, 8 GB RAM, correos ilimitados, IP dedicada',           80000.00);

-- REGISTRADORES EXTERNOS (nombres ficticios)
INSERT INTO registrador (id_registrador, nombre, url_api, activo) VALUES
 (1, 'RegistroAndino',   'https://api.registroandino.example/v1', TRUE),
 (2, 'AfriNames',        'https://api.afrinames.example/v2',      TRUE),
 (3, 'DominiosCO',       'https://api.dominiosco.example',        TRUE),
 (4, 'PacificDNS',       'https://pacificdns.example/api',        TRUE),
 (5, 'NetRegistrar Sur', 'https://netregistrar-sur.example/api',  FALSE);

-- SOLICITUDES DE HOSTING (1-9) — una por sitio web
INSERT INTO solicitud_cliente (num_referencia, id_cliente, tipo, num_plan, estado, fecha_solicitud) VALUES
 (1, 1, 'HOSTING', 1, 'VALIDADA', CURRENT_TIMESTAMP - INTERVAL '115 days'),
 (2, 1, 'HOSTING', 2, 'VALIDADA', CURRENT_TIMESTAMP - INTERVAL '90 days'),
 (3, 2, 'HOSTING', 3, 'VALIDADA', CURRENT_TIMESTAMP - INTERVAL '100 days'),
 (4, 3, 'HOSTING', 1, 'VALIDADA', CURRENT_TIMESTAMP - INTERVAL '85 days'),
 (5, 4, 'HOSTING', 2, 'VALIDADA', CURRENT_TIMESTAMP - INTERVAL '75 days'),
 (6, 4, 'HOSTING', 3, 'VALIDADA', CURRENT_TIMESTAMP - INTERVAL '40 days'),
 (7, 5, 'HOSTING', 1, 'VALIDADA', CURRENT_TIMESTAMP - INTERVAL '65 days'),
 (8, 6, 'HOSTING', 2, 'VALIDADA', CURRENT_TIMESTAMP - INTERVAL '55 days'),
 (9, 2, 'HOSTING', 1, 'VALIDADA', CURRENT_TIMESTAMP - INTERVAL '20 days');

-- SOLICITUDES DE DOMINIO (10-14)
INSERT INTO solicitud_cliente (num_referencia, id_cliente, tipo, dominio, estado, id_registrador, fecha_solicitud, fecha_envio) VALUES
 (10, 1, 'DOMINIO', 'laurashop.com',    'ENVIADA',   1,    CURRENT_TIMESTAMP - INTERVAL '100 days', CURRENT_TIMESTAMP - INTERVAL '99 days'),
 (11, 4, 'DOMINIO', 'mensahtech.com',   'ENVIADA',   2,    CURRENT_TIMESTAMP - INTERVAL '70 days',  CURRENT_TIMESTAMP - INTERVAL '69 days'),
 (12, 6, 'DOMINIO', 'herrera.co',       'ENVIADA',   1,    CURRENT_TIMESTAMP - INTERVAL '50 days',  CURRENT_TIMESTAMP - INTERVAL '48 days'),
 (13, 5, 'DOMINIO', 'cafelima.com',     'PENDIENTE', NULL, CURRENT_TIMESTAMP - INTERVAL '5 days',   NULL),
 (14, 3, 'DOMINIO', 'quito-tours.com',  'PENDIENTE', NULL, CURRENT_TIMESTAMP - INTERVAL '2 days',   NULL);

-- ACCIONES (atributo multivaluado / bitácora)
INSERT INTO solicitud_accion (num_referencia, accion, fecha_accion)
SELECT num_referencia, 'Hosting', fecha_solicitud FROM solicitud_cliente WHERE tipo = 'HOSTING';
INSERT INTO solicitud_accion (num_referencia, accion, fecha_accion) VALUES
 (10, 'Registro',      CURRENT_TIMESTAMP - INTERVAL '100 days'),
 (10, 'Validación',    CURRENT_TIMESTAMP - INTERVAL '99 days'),
 (10, 'Envío al registrador', CURRENT_TIMESTAMP - INTERVAL '99 days'),
 (11, 'Transferencia', CURRENT_TIMESTAMP - INTERVAL '70 days'),
 (11, 'Validación',    CURRENT_TIMESTAMP - INTERVAL '69 days'),
 (11, 'Envío al registrador', CURRENT_TIMESTAMP - INTERVAL '69 days'),
 (12, 'Registro',      CURRENT_TIMESTAMP - INTERVAL '50 days'),
 (12, 'Validación',    CURRENT_TIMESTAMP - INTERVAL '48 days'),
 (12, 'Envío al registrador', CURRENT_TIMESTAMP - INTERVAL '48 days'),
 (13, 'Registro',      CURRENT_TIMESTAMP - INTERVAL '5 days'),
 (14, 'Transferencia', CURRENT_TIMESTAMP - INTERVAL '2 days');

-- SITIOS WEB (cada uno enlazado a su solicitud de hosting)
INSERT INTO sitio_web (id_sitio, id_cliente, url, plataforma, plan_pago, num_plan, num_referencia, fecha_alta) VALUES
 (1, 1, 'tiendalaura.com',       'Unix',    'mensual',    1, 1, CURRENT_TIMESTAMP - INTERVAL '115 days'),
 (2, 1, 'blog-laura.co',         'Unix',    'anual',      2, 2, CURRENT_TIMESTAMP - INTERVAL '90 days'),
 (3, 2, 'perezabogados.com',     'Windows', 'semestral',  3, 3, CURRENT_TIMESTAMP - INTERVAL '100 days'),
 (4, 3, 'quitoviajes.ec',        'Unix',    'trimestral', 1, 4, CURRENT_TIMESTAMP - INTERVAL '85 days'),
 (5, 4, 'accra-market.com',      'Unix',    'mensual',    2, 5, CURRENT_TIMESTAMP - INTERVAL '75 days'),
 (6, 4, 'mensahtech.africa',     'Windows', 'anual',      3, 6, CURRENT_TIMESTAMP - INTERVAL '40 days'),
 (7, 5, 'limacafe.pe',           'Unix',    'mensual',    1, 7, CURRENT_TIMESTAMP - INTERVAL '65 days'),
 (8, 6, 'herreraautos.com.ve',   'Windows', 'trimestral', 2, 8, CURRENT_TIMESTAMP - INTERVAL '55 days'),
 (9, 2, 'perez-consultores.co',  'Unix',    'anual',      1, 9, CURRENT_TIMESTAMP - INTERVAL '20 days');

-- COBROS: hosting = precio x meses (fn_monto_hosting); dominio: registro 45.000, transferencia 30.000
INSERT INTO solicitud_cobro (num_referencia, estado, monto, fecha_creacion, fecha_pago)
SELECT s.num_referencia,
       CASE WHEN s.id_sitio IN (1, 2, 3, 5, 7) THEN 'PAGADO' ELSE 'PENDIENTE' END,
       fn_monto_hosting(s.num_plan, s.plan_pago),
       s.fecha_alta,
       CASE WHEN s.id_sitio IN (1, 2, 3, 5, 7) THEN s.fecha_alta + INTERVAL '1 day' END
FROM sitio_web s;

INSERT INTO solicitud_cobro (num_referencia, estado, monto, fecha_creacion, fecha_pago) VALUES
 (10, 'PAGADO',    45000.00, CURRENT_TIMESTAMP - INTERVAL '100 days', CURRENT_TIMESTAMP - INTERVAL '99 days'),
 (11, 'PAGADO',    30000.00, CURRENT_TIMESTAMP - INTERVAL '70 days',  CURRENT_TIMESTAMP - INTERVAL '69 days'),
 (12, 'PENDIENTE', 45000.00, CURRENT_TIMESTAMP - INTERVAL '50 days',  NULL),
 (13, 'PENDIENTE', 45000.00, CURRENT_TIMESTAMP - INTERVAL '5 days',   NULL),
 (14, 'PENDIENTE', 30000.00, CURRENT_TIMESTAMP - INTERVAL '2 days',   NULL);

-- TICKETS (los sitios 4 y 8 no tienen tickets: sirven para P6)
INSERT INTO ticket (id_ticket, id_sitio, id_tecnico, estado, prioridad, titulo, descripcion, observaciones, fecha_creacion, fecha_cierre) VALUES
 (1,  1, 1,    'Cerrado',     1, 'Certificado SSL vencido',      'El navegador muestra que el sitio no es seguro.',        'Se renovó el certificado SSL.',            CURRENT_TIMESTAMP - INTERVAL '100 days', CURRENT_TIMESTAMP - INTERVAL '99 days 20 hours'),
 (2,  1, 2,    'Cerrado',     2, 'Sitio caído en horas pico',    'Error 503 entre las 7 y 9 p. m.',                         'Se ampliaron los workers de PHP.',          CURRENT_TIMESTAMP - INTERVAL '60 days',  CURRENT_TIMESTAMP - INTERVAL '58 days'),
 (3,  2, NULL, 'Abierto',     1, 'No llegan los correos',        'Los correos del formulario de contacto no llegan.',       NULL,                                        CURRENT_TIMESTAMP - INTERVAL '3 days',   NULL),
 (4,  3, 1,    'En progreso', 3, 'Base de datos corrupta',       'La tabla de clientes del sitio no carga.',                NULL,                                        CURRENT_TIMESTAMP - INTERVAL '1 day',    NULL),
 (5,  3, 2,    'Cerrado',     1, 'Cambio de PHP',                'Solicito actualizar a PHP 8.3.',                          'Versión actualizada.',                      CURRENT_TIMESTAMP - INTERVAL '80 days',  CURRENT_TIMESTAMP - INTERVAL '79 days 18 hours'),
 (6,  5, 1,    'Cerrado',     2, 'Lentitud en la tienda',        'Las páginas tardan más de 10 segundos.',                  'Se activó la caché y se optimizaron imágenes.', CURRENT_TIMESTAMP - INTERVAL '50 days', CURRENT_TIMESTAMP - INTERVAL '48 days 12 hours'),
 (7,  6, NULL, 'Abierto',     2, 'Error al subir archivos',      'El FTP rechaza archivos de más de 10 MB.',                NULL,                                        CURRENT_TIMESTAMP - INTERVAL '6 days',   NULL),
 (8,  6, 2,    'Cerrado',     3, 'Ataque de fuerza bruta',       'Muchos intentos de acceso al panel de administración.',   'Se bloquearon IP y se activó 2FA.',         CURRENT_TIMESTAMP - INTERVAL '30 days',  CURRENT_TIMESTAMP - INTERVAL '29 days 22 hours'),
 (9,  7, NULL, 'Abierto',     1, 'Cambiar DNS',                  'Necesito apuntar el dominio a un nuevo servidor.',        NULL,                                        CURRENT_TIMESTAMP - INTERVAL '2 days',   NULL),
 (10, 9, 1,    'Cerrado',     1, 'Acceso al panel',              'No recuerdo el usuario del panel de control.',            'Se enviaron las credenciales al correo.',  CURRENT_TIMESTAMP - INTERVAL '15 days',  CURRENT_TIMESTAMP - INTERVAL '14 days 23 hours'),
 (11, 1, 2,    'En progreso', 2, 'Respaldo no restaurado',       'El respaldo de ayer no se puede restaurar.',              NULL,                                        CURRENT_TIMESTAMP - INTERVAL '4 days',   NULL),
 (12, 5, 1,    'Cerrado',     3, 'Pagos en línea fallando',      'La pasarela del sitio devuelve error 500.',               'Se corrigió la configuración del servidor.', CURRENT_TIMESTAMP - INTERVAL '20 days', CURRENT_TIMESTAMP - INTERVAL '19 days 16 hours');

-- AJUSTE DE SECUENCIAS (se insertaron ids explícitos)
SELECT setval(pg_get_serial_sequence('usuario', 'id_usuario'),               (SELECT MAX(id_usuario)     FROM usuario));
SELECT setval(pg_get_serial_sequence('empleado', 'id_empleado'),             (SELECT MAX(id_empleado)    FROM empleado));
SELECT setval(pg_get_serial_sequence('cliente', 'id_cliente'),               (SELECT MAX(id_cliente)     FROM cliente));
SELECT setval(pg_get_serial_sequence('registrador', 'id_registrador'),       (SELECT MAX(id_registrador) FROM registrador));
SELECT setval(pg_get_serial_sequence('solicitud_cliente', 'num_referencia'), (SELECT MAX(num_referencia) FROM solicitud_cliente));
SELECT setval(pg_get_serial_sequence('sitio_web', 'id_sitio'),               (SELECT MAX(id_sitio)       FROM sitio_web));
SELECT setval(pg_get_serial_sequence('ticket', 'id_ticket'),                 (SELECT MAX(id_ticket)      FROM ticket));
