package co.edu.udistrital.chibchaweb.repositorio;

import co.edu.udistrital.chibchaweb.modelo.SitioWeb;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Acceso a la tabla sitio_web y a la vista v_sitios_cliente. */
@Repository
public class SitioRepositorio {

    private static final RowMapper<SitioWeb> MAPPER = (rs, i) -> new SitioWeb(
            rs.getInt("id_sitio"), rs.getInt("id_cliente"), rs.getString("url"), rs.getString("plataforma"),
            rs.getString("plan_pago"), rs.getInt("num_plan"), (Integer) rs.getObject("num_referencia"),
            rs.getObject("fecha_alta", LocalDateTime.class));

    private static final String COLUMNAS = "SELECT id_sitio, id_cliente, url, plataforma, plan_pago, num_plan, "
            + "num_referencia, fecha_alta FROM sitio_web ";

    private final JdbcTemplate jdbc;

    public SitioRepositorio(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<SitioWeb> listar() {
        return jdbc.query(COLUMNAS + "ORDER BY id_sitio", MAPPER);
    }

    public Optional<SitioWeb> buscar(int id) {
        return jdbc.query(COLUMNAS + "WHERE id_sitio = ?", MAPPER, id).stream().findFirst();
    }

    /** Inserta un sitio. numReferencia puede ser null (sitio creado por CRUD, sin solicitud). */
    public int crear(int idCliente, String url, String plataforma, String planPago, int numPlan, Integer numReferencia) {
        return jdbc.queryForObject(
                "INSERT INTO sitio_web (id_cliente, url, plataforma, plan_pago, num_plan, num_referencia) "
                        + "VALUES (?, lower(?), ?, ?, ?, ?) RETURNING id_sitio",
                Integer.class, idCliente, url, plataforma, planPago, numPlan, numReferencia);
    }

    public int actualizar(int id, int idCliente, String url, String plataforma, String planPago, int numPlan) {
        return jdbc.update("UPDATE sitio_web SET id_cliente = ?, url = lower(?), plataforma = ?, plan_pago = ?, "
                + "num_plan = ? WHERE id_sitio = ?", idCliente, url, plataforma, planPago, numPlan, id);
    }

    public int eliminar(int id) {
        return jdbc.update("DELETE FROM sitio_web WHERE id_sitio = ?", id);
    }

    /** true si el sitio existe y pertenece al cliente indicado (RF-15). */
    public boolean perteneceACliente(int idSitio, int idCliente) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM sitio_web WHERE id_sitio = ? AND id_cliente = ?",
                Integer.class, idSitio, idCliente);
        return n != null && n > 0;
    }

    /** Lectura de la vista de simplificación v_sitios_cliente (R4). */
    public List<Map<String, Object>> detalle() {
        return jdbc.queryForList("SELECT * FROM v_sitios_cliente ORDER BY id_sitio");
    }
}
