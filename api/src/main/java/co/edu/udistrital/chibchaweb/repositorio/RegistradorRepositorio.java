package co.edu.udistrital.chibchaweb.repositorio;

import co.edu.udistrital.chibchaweb.modelo.Registrador;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** Acceso a la tabla registrador. */
@Repository
public class RegistradorRepositorio {

    private static final RowMapper<Registrador> MAPPER = (rs, i) -> new Registrador(
            rs.getInt("id_registrador"), rs.getString("nombre"), rs.getString("url_api"), rs.getBoolean("activo"));

    private static final String COLUMNAS = "SELECT id_registrador, nombre, url_api, activo FROM registrador ";

    private final JdbcTemplate jdbc;

    public RegistradorRepositorio(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Registrador> listar() {
        return jdbc.query(COLUMNAS + "ORDER BY id_registrador", MAPPER);
    }

    public List<Registrador> activos() {
        return jdbc.query(COLUMNAS + "WHERE activo ORDER BY id_registrador", MAPPER);
    }

    public Optional<Registrador> buscar(int id) {
        return jdbc.query(COLUMNAS + "WHERE id_registrador = ?", MAPPER, id).stream().findFirst();
    }

    public int crear(String nombre, String urlApi, boolean activo) {
        return jdbc.queryForObject(
                "INSERT INTO registrador (nombre, url_api, activo) VALUES (?, ?, ?) RETURNING id_registrador",
                Integer.class, nombre, urlApi, activo);
    }

    public int actualizar(int id, String nombre, String urlApi, boolean activo) {
        return jdbc.update("UPDATE registrador SET nombre = ?, url_api = ?, activo = ? WHERE id_registrador = ?",
                nombre, urlApi, activo, id);
    }

    public int eliminar(int id) {
        return jdbc.update("DELETE FROM registrador WHERE id_registrador = ?", id);
    }
}
