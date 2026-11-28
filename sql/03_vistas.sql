-- =============================================================================
-- PROYECTO CHIBCHAWEB - 03_vistas.sql
-- Vistas usadas por la API (R4). Cada una indica el endpoint que la consume.
-- =============================================================================

-- -----------------------------------------------------------------------------
-- VISTA: v_sitios_cliente  (tipo: simplificación)
-- Combina sitio_web, plan_hosting, cliente y usuario.
-- Muestra cada sitio con su plan, el valor del periodo de pago y los datos del
-- propietario, para no repetir este JOIN de 4 tablas en cada consulta.
-- Usada en: GET /sitios/detalle y GET /clientes/{id}/sitios
-- -----------------------------------------------------------------------------
CREATE OR REPLACE VIEW v_sitios_cliente AS
SELECT s.id_sitio,
       s.url,
       s.plataforma,
       s.plan_pago,
       s.fecha_alta,
       ph.num_plan,
       ph.nombre                                         AS plan,
       ph.precio                                         AS precio_mensual,
       ph.precio * fn_meses_plan_pago(s.plan_pago)       AS valor_periodo,
       c.id_cliente,
       u.nombres || ' ' || u.apellidos                   AS propietario,
       u.correo                                          AS correo_propietario,
       c.pais_nacimiento                                 AS pais
FROM   sitio_web    s
JOIN   plan_hosting ph ON ph.num_plan   = s.num_plan
JOIN   cliente      c  ON c.id_cliente  = s.id_cliente
JOIN   usuario      u  ON u.id_usuario  = c.id_usuario;

-- -----------------------------------------------------------------------------
-- VISTA: v_reporte_tickets_cliente  (tipo: reporte — responde P10)
-- Combina cliente, usuario, sitio_web y ticket.
-- Por cada cliente cuenta sus tickets totales y por estado. LEFT JOIN para que
-- los clientes sin tickets aparezcan con 0. COUNT(t.id_ticket) no cuenta NULL.
-- Usada en: GET /reportes/tickets-por-cliente
-- -----------------------------------------------------------------------------
CREATE OR REPLACE VIEW v_reporte_tickets_cliente AS
SELECT c.id_cliente,
       u.nombres || ' ' || u.apellidos                              AS cliente,
       COUNT(DISTINCT s.id_sitio)                                   AS sitios,
       COUNT(t.id_ticket)                                           AS total_tickets,
       COUNT(t.id_ticket) FILTER (WHERE t.estado = 'Abierto')       AS abiertos,
       COUNT(t.id_ticket) FILTER (WHERE t.estado = 'En progreso')   AS en_progreso,
       COUNT(t.id_ticket) FILTER (WHERE t.estado = 'Cerrado')       AS cerrados
FROM   cliente   c
JOIN   usuario   u ON u.id_usuario = c.id_usuario
LEFT JOIN sitio_web s ON s.id_cliente = c.id_cliente
LEFT JOIN ticket    t ON t.id_sitio   = s.id_sitio
GROUP  BY c.id_cliente, u.nombres, u.apellidos
ORDER  BY total_tickets DESC, cliente;

-- -----------------------------------------------------------------------------
-- VISTA: v_clientes_publico  (tipo: seguridad — RNF-03 / RNF-04)
-- Combina cliente y usuario sin exponer la tarjeta cifrada ni la contraseña:
-- de la tarjeta solo muestra franquicia, últimos 4 dígitos y vencimiento.
-- Usada en: GET /clientes y GET /clientes/{id}. El usuario de reportes solo
-- puede leer esta vista, no la tabla cliente.
-- -----------------------------------------------------------------------------
CREATE OR REPLACE VIEW v_clientes_publico AS
SELECT c.id_cliente,
       u.id_usuario,
       u.nombres,
       u.apellidos,
       u.correo,
       u.telefono,
       c.pais_nacimiento,
       c.direccion,
       c.franquicia_tarjeta,
       '**** ' || c.tarjeta_ultimos4 AS tarjeta,
       c.tarjeta_expiracion
FROM   cliente c
JOIN   usuario u ON u.id_usuario = c.id_usuario;

-- -----------------------------------------------------------------------------
-- VISTA: v_cobros_por_plan_pago  (tipo: reporte — responde P7)
-- Combina solicitud_cobro, solicitud_cliente y sitio_web.
-- Suma y cuenta los cobros de hosting por plan de pago, separando pagado y
-- pendiente. Solo incluye cobros de hosting (los de dominio no tienen sitio).
-- Usada en: GET /reportes/cobros-por-plan-pago
-- -----------------------------------------------------------------------------
CREATE OR REPLACE VIEW v_cobros_por_plan_pago AS
SELECT s.plan_pago,
       COUNT(co.num_solicitud)                                          AS cobros,
       SUM(co.monto)                                                    AS monto_total,
       COALESCE(SUM(co.monto) FILTER (WHERE co.estado = 'PAGADO'), 0)   AS monto_pagado,
       COALESCE(SUM(co.monto) FILTER (WHERE co.estado = 'PENDIENTE'), 0) AS monto_pendiente
FROM   solicitud_cobro   co
JOIN   solicitud_cliente sc ON sc.num_referencia = co.num_referencia
JOIN   sitio_web         s  ON s.num_referencia  = sc.num_referencia
GROUP  BY s.plan_pago
ORDER  BY monto_total DESC;
