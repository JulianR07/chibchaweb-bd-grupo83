package co.edu.udistrital.chibchaweb.repositorio;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

/**
 * Consultas de reporte. Las que usan SUBCONSULTA (R3) y las que leen VISTAS (R4)
 * están marcadas. Las mismas consultas están en sql/06_consultas_negocio.sql.
 */
@Repository
public class ReporteRepositorio {

    private final JdbcTemplate jdbc;

    public ReporteRepositorio(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * R3 · SUBCONSULTA en WHERE (NOT EXISTS correlacionado) — pregunta P6.
     * Clientes que tienen al menos un sitio web pero nunca han reportado un ticket.
     */
    public List<Map<String, Object>> clientesSinTickets() {
        return jdbc.queryForList(
                "SELECT c.id_cliente, u.nombres || ' ' || u.apellidos AS cliente, u.correo, "
                + "       (SELECT COUNT(*) FROM sitio_web s WHERE s.id_cliente = c.id_cliente) AS sitios "
                + "FROM cliente c JOIN usuario u ON u.id_usuario = c.id_usuario "
                + "WHERE EXISTS (SELECT 1 FROM sitio_web s WHERE s.id_cliente = c.id_cliente) "
                + "  AND NOT EXISTS (SELECT 1 FROM ticket t JOIN sitio_web s ON s.id_sitio = t.id_sitio "
                + "                  WHERE s.id_cliente = c.id_cliente) "
                + "ORDER BY c.id_cliente");
    }

    /**
     * R3 · SUBCONSULTA en WHERE (IN) y en SELECT (escalar) — pregunta P4.
     * Clientes con cobros PENDIENTES creados hace más de N días y su deuda total pendiente.
     */
    public List<Map<String, Object>> cobrosPendientes(int dias) {
        return jdbc.queryForList(
                "SELECT c.id_cliente, u.nombres || ' ' || u.apellidos AS cliente, u.correo, "
                + "       (SELECT SUM(co.monto) FROM solicitud_cobro co "
                + "        JOIN solicitud_cliente sc ON sc.num_referencia = co.num_referencia "
                + "        WHERE sc.id_cliente = c.id_cliente AND co.estado = 'PENDIENTE') AS total_pendiente "
                + "FROM cliente c JOIN usuario u ON u.id_usuario = c.id_usuario "
                + "WHERE c.id_cliente IN (SELECT sc.id_cliente FROM solicitud_cobro co "
                + "                       JOIN solicitud_cliente sc ON sc.num_referencia = co.num_referencia "
                + "                       WHERE co.estado = 'PENDIENTE' "
                + "                         AND co.fecha_creacion < CURRENT_TIMESTAMP - make_interval(days => ?)) "
                + "ORDER BY total_pendiente DESC", dias);
    }

    /**
     * R3 · SUBCONSULTA en FROM (tabla derivada) — pregunta P5.
     * Tiempo promedio de resolución (horas) de los tickets cerrados por nivel de servicio.
     */
    public List<Map<String, Object>> tiempoResolucion() {
        return jdbc.queryForList(
                "SELECT r.prioridad, COUNT(*) AS tickets_cerrados, ROUND(AVG(r.horas), 1) AS horas_promedio "
                + "FROM (SELECT prioridad, EXTRACT(EPOCH FROM (fecha_cierre - fecha_creacion)) / 3600 AS horas "
                + "      FROM ticket WHERE estado = 'Cerrado') r "
                + "GROUP BY r.prioridad ORDER BY r.prioridad");
    }

    /**
     * R3 · SUBCONSULTA en WHERE (escalar con AVG) sobre otra subconsulta en FROM.
     * Clientes cuyo número de tickets supera el promedio de tickets por cliente.
     */
    public List<Map<String, Object>> clientesSobrePromedioTickets() {
        return jdbc.queryForList(
                "SELECT v.id_cliente, v.cliente, v.total_tickets, "
                + "       (SELECT ROUND(AVG(total_tickets), 2) FROM v_reporte_tickets_cliente) AS promedio "
                + "FROM v_reporte_tickets_cliente v "
                + "WHERE v.total_tickets > (SELECT AVG(total_tickets) FROM v_reporte_tickets_cliente) "
                + "ORDER BY v.total_tickets DESC");
    }

    /** R4 · VISTA v_reporte_tickets_cliente — pregunta P10. */
    public List<Map<String, Object>> ticketsPorCliente() {
        return jdbc.queryForList("SELECT * FROM v_reporte_tickets_cliente");
    }

    /** R4 · VISTA v_cobros_por_plan_pago — pregunta P7. */
    public List<Map<String, Object>> cobrosPorPlanPago() {
        return jdbc.queryForList("SELECT * FROM v_cobros_por_plan_pago");
    }

    /** P8: los cinco registradores con más solicitudes enviadas. */
    public List<Map<String, Object>> topRegistradores() {
        return jdbc.queryForList(
                "SELECT r.id_registrador, r.nombre, COUNT(sc.num_referencia) AS solicitudes_enviadas "
                + "FROM registrador r LEFT JOIN solicitud_cliente sc "
                + "  ON sc.id_registrador = r.id_registrador AND sc.estado = 'ENVIADA' "
                + "GROUP BY r.id_registrador, r.nombre ORDER BY solicitudes_enviadas DESC, r.nombre LIMIT 5");
    }
}
