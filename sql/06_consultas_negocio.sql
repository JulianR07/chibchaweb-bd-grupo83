-- =============================================================================
-- PROYECTO CHIBCHAWEB - 06_consultas_negocio.sql
-- Las 10 preguntas de negocio de la Entrega 1 (sección 2.7) respondidas en SQL.
-- Las marcadas con [API] están expuestas como endpoint.
-- =============================================================================

-- P1. ¿Cuántos clientes hay por país y por paquete de hosting?
SELECT c.pais_nacimiento AS pais, ph.nombre AS plan, COUNT(DISTINCT c.id_cliente) AS clientes
FROM   cliente c
JOIN   sitio_web s     ON s.id_cliente = c.id_cliente
JOIN   plan_hosting ph ON ph.num_plan  = s.num_plan
GROUP  BY c.pais_nacimiento, ph.nombre
ORDER  BY pais, plan;

-- P2. ¿Cuántos sitios web hay por plataforma y por plan de pago?
SELECT plataforma, plan_pago, COUNT(*) AS sitios
FROM   sitio_web
GROUP  BY plataforma, plan_pago
ORDER  BY plataforma, plan_pago;

-- P3. ¿Cuántas solicitudes de dominio hay por tipo y por mes?
SELECT to_char(sc.fecha_solicitud, 'YYYY-MM') AS mes, sa.accion AS tipo, COUNT(*) AS solicitudes
FROM   solicitud_cliente sc
JOIN   solicitud_accion  sa ON sa.num_referencia = sc.num_referencia
WHERE  sc.tipo = 'DOMINIO' AND sa.accion IN ('Registro', 'Transferencia')
GROUP  BY mes, sa.accion
ORDER  BY mes, tipo;

-- P4. [API GET /reportes/cobros-pendientes?dias=30]
-- ¿Qué clientes tienen cobros pendientes hace más de 30 días?
-- Subconsulta en el WHERE (IN) y subconsulta escalar en el SELECT.
SELECT c.id_cliente,
       u.nombres || ' ' || u.apellidos AS cliente,
       (SELECT SUM(co.monto)
        FROM   solicitud_cobro co
        JOIN   solicitud_cliente sc ON sc.num_referencia = co.num_referencia
        WHERE  sc.id_cliente = c.id_cliente AND co.estado = 'PENDIENTE') AS total_pendiente
FROM   cliente c
JOIN   usuario u ON u.id_usuario = c.id_usuario
WHERE  c.id_cliente IN (SELECT sc.id_cliente
                        FROM   solicitud_cobro co
                        JOIN   solicitud_cliente sc ON sc.num_referencia = co.num_referencia
                        WHERE  co.estado = 'PENDIENTE'
                          AND  co.fecha_creacion < CURRENT_TIMESTAMP - INTERVAL '30 days');

-- P5. [API GET /reportes/tiempo-resolucion]
-- ¿Tiempo promedio de resolución de los tickets por nivel de servicio? (subconsulta en FROM)
SELECT r.prioridad, COUNT(*) AS tickets_cerrados, ROUND(AVG(r.horas), 1) AS horas_promedio
FROM  (SELECT prioridad, EXTRACT(EPOCH FROM (fecha_cierre - fecha_creacion)) / 3600 AS horas
       FROM   ticket
       WHERE  estado = 'Cerrado') r
GROUP BY r.prioridad
ORDER BY r.prioridad;

-- P6. [API GET /reportes/clientes-sin-tickets]
-- ¿Qué clientes con sitio web nunca han reportado un ticket? (NOT EXISTS correlacionado)
SELECT c.id_cliente, u.nombres || ' ' || u.apellidos AS cliente
FROM   cliente c
JOIN   usuario u ON u.id_usuario = c.id_usuario
WHERE  EXISTS     (SELECT 1 FROM sitio_web s WHERE s.id_cliente = c.id_cliente)
  AND  NOT EXISTS (SELECT 1
                   FROM   ticket t
                   JOIN   sitio_web s ON s.id_sitio = t.id_sitio
                   WHERE  s.id_cliente = c.id_cliente);

-- P7. [API GET /reportes/cobros-por-plan-pago] ¿Monto total de cobros por plan de pago?
SELECT * FROM v_cobros_por_plan_pago;

-- P8. [API GET /reportes/top-registradores]
-- ¿Cuáles son los cinco registradores a los que se han enviado más solicitudes?
SELECT r.nombre, COUNT(sc.num_referencia) AS solicitudes_enviadas
FROM   registrador r
LEFT JOIN solicitud_cliente sc ON sc.id_registrador = r.id_registrador AND sc.estado = 'ENVIADA'
GROUP  BY r.id_registrador, r.nombre
ORDER  BY solicitudes_enviadas DESC, r.nombre
LIMIT  5;

-- P9. ¿Cuántos empleados hay por rol o cargo?
SELECT rol_asignado AS rol, COUNT(*) AS empleados
FROM   empleado_rol
GROUP  BY rol_asignado
ORDER  BY empleados DESC, rol;

-- P10. [API GET /reportes/tickets-por-cliente] ¿Cuántos tickets ha reportado cada cliente?
SELECT * FROM v_reporte_tickets_cliente;
