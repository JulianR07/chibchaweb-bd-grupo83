package co.edu.udistrital.chibchaweb.repositorio;

import co.edu.udistrital.chibchaweb.modelo.Sesion;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** Acceso a la tabla sesion: crea, valida y elimina los tokens de inicio de sesión. */
@Repository
public class SesionRepositorio {

    private final JdbcTemplate jdbc;

    public SesionRepositorio(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Crea una sesión de 8 horas (DEFAULT de la tabla) y devuelve el token UUID. */
    public String crear(int idUsuario) {
        jdbc.update("DELETE FROM sesion WHERE id_usuario = ? AND fecha_expira < CURRENT_TIMESTAMP", idUsuario);
        return jdbc.queryForObject("INSERT INTO sesion (id_usuario) VALUES (?) RETURNING token::text",
                String.class, idUsuario);
    }

    /** Sesión vigente del token, con los datos y roles del usuario. Vacío si no existe o expiró. */
    public Optional<Sesion> buscar(String token) {
        return jdbc.query(
                "SELECT s.token::text AS token, u.id_usuario, u.nombres || ' ' || u.apellidos AS nombre, u.correo, "
                + "       c.id_cliente, e.id_empleado, "
                + "       (SELECT string_agg(er.rol_asignado, '|' ORDER BY er.rol_asignado) "
                + "        FROM empleado_rol er WHERE er.id_empleado = e.id_empleado) AS roles "
                + "FROM sesion s "
                + "JOIN usuario u       ON u.id_usuario = s.id_usuario "
                + "LEFT JOIN cliente c  ON c.id_usuario = u.id_usuario "
                + "LEFT JOIN empleado e ON e.id_usuario = u.id_usuario "
                + "WHERE s.token = ?::uuid AND s.fecha_expira > CURRENT_TIMESTAMP AND NOT u.bloqueado",
                (rs, i) -> {
                    Integer idCliente = (Integer) rs.getObject("id_cliente");
                    String r = rs.getString("roles");
                    List<String> roles = new ArrayList<>();
                    if (idCliente != null) roles.add(Sesion.CLIENTE);
                    if (r != null) roles.addAll(Arrays.asList(r.split("\\|")));
                    return new Sesion(rs.getString("token"), rs.getInt("id_usuario"), rs.getString("nombre"),
                            rs.getString("correo"), idCliente, (Integer) rs.getObject("id_empleado"), roles);
                }, token).stream().findFirst();
    }

    public void eliminar(String token) {
        jdbc.update("DELETE FROM sesion WHERE token = ?::uuid", token);
    }
}
