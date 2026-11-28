package co.edu.udistrital.chibchaweb.repositorio;

import co.edu.udistrital.chibchaweb.modelo.Ticket;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Acceso a la tabla ticket. El trigger trg_ticket_control (02_funciones_triggers.sql)
 * pone la fecha de cierre y rechaza cambios sobre tickets cerrados.
 */
@Repository
public class TicketRepositorio {

    private static final RowMapper<Ticket> MAPPER = (rs, i) -> new Ticket(
            rs.getInt("id_ticket"), rs.getInt("id_sitio"), (Integer) rs.getObject("id_tecnico"),
            rs.getString("estado"), rs.getInt("prioridad"), rs.getString("titulo"), rs.getString("descripcion"),
            rs.getString("observaciones"), rs.getObject("fecha_creacion", LocalDateTime.class),
            rs.getObject("fecha_cierre", LocalDateTime.class));

    private static final String COLUMNAS = "SELECT id_ticket, id_sitio, id_tecnico, estado, prioridad, titulo, "
            + "descripcion, observaciones, fecha_creacion, fecha_cierre FROM ticket ";

    private final JdbcTemplate jdbc;

    public TicketRepositorio(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** RF-18: lista los tickets; si prioridad no es null filtra por nivel de servicio. */
    public List<Ticket> listar(Integer prioridad, String estado) {
        return jdbc.query(COLUMNAS + "WHERE (?::int IS NULL OR prioridad = ?::int) "
                        + "AND (?::varchar IS NULL OR estado = ?::varchar) "
                        + "ORDER BY (estado = 'Cerrado'), prioridad DESC, fecha_creacion",
                MAPPER, prioridad, prioridad, estado, estado);
    }

    /** Tickets de los sitios de un cliente (portal del cliente), con la URL del sitio. */
    public List<Map<String, Object>> listarPorCliente(int idCliente) {
        return jdbc.queryForList("SELECT t.id_ticket, t.id_sitio, s.url, t.titulo, t.descripcion, t.estado, t.prioridad, "
                + "t.observaciones, t.fecha_creacion, t.fecha_cierre FROM ticket t "
                + "JOIN sitio_web s ON s.id_sitio = t.id_sitio WHERE s.id_cliente = ? "
                + "ORDER BY (t.estado = 'Cerrado'), t.fecha_creacion DESC", idCliente);
    }

    /** Tickets con el sitio y el cliente, para el panel de servicio técnico. */
    public List<Map<String, Object>> listarDetalle(Integer prioridad, String estado) {
        return jdbc.queryForList("SELECT t.id_ticket, t.id_sitio, s.url, u.nombres || ' ' || u.apellidos AS cliente, "
                + "t.titulo, t.descripcion, t.estado, t.prioridad, t.observaciones, t.fecha_creacion, t.fecha_cierre, "
                + "(SELECT ut.nombres || ' ' || ut.apellidos FROM empleado e JOIN usuario ut ON ut.id_usuario = e.id_usuario "
                + " WHERE e.id_empleado = t.id_tecnico) AS tecnico "
                + "FROM ticket t JOIN sitio_web s ON s.id_sitio = t.id_sitio "
                + "JOIN cliente c ON c.id_cliente = s.id_cliente JOIN usuario u ON u.id_usuario = c.id_usuario "
                + "WHERE (?::int IS NULL OR t.prioridad = ?::int) AND (?::varchar IS NULL OR t.estado = ?::varchar) "
                + "ORDER BY (t.estado = 'Cerrado'), t.prioridad DESC, t.fecha_creacion", prioridad, prioridad, estado, estado);
    }

    public Optional<Ticket> buscar(int id) {
        return jdbc.query(COLUMNAS + "WHERE id_ticket = ?", MAPPER, id).stream().findFirst();
    }

    public int crear(int idSitio, Integer idTecnico, String estado, int prioridad, String titulo,
                     String descripcion, String observaciones) {
        return jdbc.queryForObject(
                "INSERT INTO ticket (id_sitio, id_tecnico, estado, prioridad, titulo, descripcion, observaciones) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id_ticket",
                Integer.class, idSitio, idTecnico, estado, prioridad, titulo, descripcion, observaciones);
    }

    public int actualizar(int id, int idSitio, Integer idTecnico, String estado, int prioridad, String titulo,
                          String descripcion, String observaciones) {
        return jdbc.update("UPDATE ticket SET id_sitio = ?, id_tecnico = ?, estado = ?, prioridad = ?, titulo = ?, "
                        + "descripcion = ?, observaciones = ? WHERE id_ticket = ?",
                idSitio, idTecnico, estado, prioridad, titulo, descripcion, observaciones, id);
    }

    public int eliminar(int id) {
        return jdbc.update("DELETE FROM ticket WHERE id_ticket = ?", id);
    }

    /** RF-20: sube un nivel de servicio y deja el ticket En progreso. */
    public int escalar(int id) {
        return jdbc.update("UPDATE ticket SET prioridad = prioridad + 1, estado = 'En progreso' "
                + "WHERE id_ticket = ? AND prioridad < 3 AND estado <> 'Cerrado'", id);
    }

    /** RF-21: cierra el ticket; el trigger registra fecha_cierre. */
    public int cerrar(int id, Integer idTecnico, String observaciones) {
        return jdbc.update("UPDATE ticket SET estado = 'Cerrado', observaciones = ?, "
                + "id_tecnico = COALESCE(?, id_tecnico) WHERE id_ticket = ?", observaciones, idTecnico, id);
    }
}
