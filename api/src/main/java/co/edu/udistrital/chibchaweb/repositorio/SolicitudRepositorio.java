package co.edu.udistrital.chibchaweb.repositorio;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Acceso a solicitud_cliente, solicitud_accion y solicitud_cobro. */
@Repository
public class SolicitudRepositorio {

    private static final String CONSULTA_SOLICITUD =
            "SELECT sc.num_referencia, sc.id_cliente, sc.tipo, sc.num_plan, sc.dominio, sc.estado, "
            + "       sc.id_registrador, sc.fecha_solicitud, sc.fecha_envio, "
            + "       (SELECT string_agg(sa.accion, ', ' ORDER BY sa.fecha_accion, sa.accion) "
            + "        FROM solicitud_accion sa WHERE sa.num_referencia = sc.num_referencia) AS acciones, "
            + "       co.num_solicitud, co.estado AS estado_cobro, co.monto "
            + "FROM solicitud_cliente sc "
            + "LEFT JOIN solicitud_cobro co ON co.num_referencia = sc.num_referencia ";

    private final JdbcTemplate jdbc;

    public SolicitudRepositorio(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public int crearHosting(int idCliente, int numPlan) {
        return jdbc.queryForObject("INSERT INTO solicitud_cliente (id_cliente, tipo, num_plan, estado) "
                + "VALUES (?, 'HOSTING', ?, 'VALIDADA') RETURNING num_referencia", Integer.class, idCliente, numPlan);
    }

    public int crearDominio(int idCliente, String dominio) {
        return jdbc.queryForObject("INSERT INTO solicitud_cliente (id_cliente, tipo, dominio, estado) "
                + "VALUES (?, 'DOMINIO', ?, 'PENDIENTE') RETURNING num_referencia", Integer.class, idCliente, dominio);
    }

    public void registrarAccion(int numReferencia, String accion) {
        jdbc.update("INSERT INTO solicitud_accion (num_referencia, accion) VALUES (?, ?)", numReferencia, accion);
    }

    public int crearCobro(int numReferencia, BigDecimal monto) {
        return jdbc.queryForObject("INSERT INTO solicitud_cobro (num_referencia, monto) VALUES (?, ?) "
                + "RETURNING num_solicitud", Integer.class, numReferencia, monto);
    }

    public Optional<Map<String, Object>> buscar(int numReferencia) {
        return jdbc.queryForList(CONSULTA_SOLICITUD + "WHERE sc.num_referencia = ?", numReferencia)
                .stream().findFirst();
    }

    public List<Map<String, Object>> listar(Integer idCliente, String tipo) {
        return jdbc.queryForList(CONSULTA_SOLICITUD
                        + "WHERE (?::int IS NULL OR sc.id_cliente = ?::int) "
                        + "AND (?::varchar IS NULL OR sc.tipo = ?::varchar) ORDER BY sc.num_referencia DESC",
                idCliente, idCliente, tipo, tipo);
    }

    /** RN-13: ¿el dominio ya tiene una solicitud PENDIENTE o VALIDADA? */
    public boolean dominioConSolicitudActiva(String dominio) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM solicitud_cliente WHERE dominio = ? "
                + "AND estado IN ('PENDIENTE', 'VALIDADA')", Integer.class, dominio);
        return n != null && n > 0;
    }

    /** RF-11 (simulado): ¿el dominio ya fue registrado por ChibchaWeb (solicitud de registro ENVIADA)? */
    public boolean dominioYaRegistrado(String dominio) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM solicitud_cliente sc "
                + "JOIN solicitud_accion sa ON sa.num_referencia = sc.num_referencia AND sa.accion = 'Registro' "
                + "WHERE sc.dominio = ? AND sc.estado = 'ENVIADA'", Integer.class, dominio);
        return n != null && n > 0;
    }

    public int marcarEnviada(int numReferencia, int idRegistrador) {
        return jdbc.update("UPDATE solicitud_cliente SET estado = 'ENVIADA', id_registrador = ?, "
                + "fecha_envio = CURRENT_TIMESTAMP WHERE num_referencia = ? AND estado IN ('PENDIENTE', 'VALIDADA')",
                idRegistrador, numReferencia);
    }

    /** El registrador rechazó la solicitud: queda RECHAZADA (libera el dominio para otra solicitud, RN-13). */
    public int marcarRechazada(int numReferencia, int idRegistrador) {
        return jdbc.update("UPDATE solicitud_cliente SET estado = 'RECHAZADA', id_registrador = ?, "
                + "fecha_envio = CURRENT_TIMESTAMP WHERE num_referencia = ? AND estado = 'PENDIENTE'",
                idRegistrador, numReferencia);
    }

    /** Anula el cobro de una solicitud rechazada (solo si aún no se había pagado). */
    public int rechazarCobro(int numReferencia) {
        return jdbc.update("UPDATE solicitud_cobro SET estado = 'RECHAZADO' WHERE num_referencia = ? "
                + "AND estado = 'PENDIENTE'", numReferencia);
    }

    // ------------------------------- Cobros -------------------------------

    public List<Map<String, Object>> listarCobros(String estado, Integer idCliente) {
        return jdbc.queryForList("SELECT co.num_solicitud, co.num_referencia, sc.tipo, sc.id_cliente, "
                + "u.nombres || ' ' || u.apellidos AS cliente, co.estado, co.monto, co.fecha_creacion, co.fecha_pago "
                + "FROM solicitud_cobro co "
                + "JOIN solicitud_cliente sc ON sc.num_referencia = co.num_referencia "
                + "JOIN cliente c ON c.id_cliente = sc.id_cliente "
                + "JOIN usuario u ON u.id_usuario = c.id_usuario "
                + "WHERE (?::varchar IS NULL OR co.estado = ?::varchar) AND (?::int IS NULL OR sc.id_cliente = ?::int) "
                + "ORDER BY co.num_solicitud DESC",
                estado, estado, idCliente, idCliente);
    }

    /** Marca un cobro PENDIENTE como PAGADO. El trigger trg_cobro_control pone fecha_pago. */
    public int pagarCobro(int numSolicitud) {
        return jdbc.update("UPDATE solicitud_cobro SET estado = 'PAGADO' WHERE num_solicitud = ? "
                + "AND estado = 'PENDIENTE'", numSolicitud);
    }
}
