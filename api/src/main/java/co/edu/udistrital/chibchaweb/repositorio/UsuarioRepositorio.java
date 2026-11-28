package co.edu.udistrital.chibchaweb.repositorio;

import co.edu.udistrital.chibchaweb.modelo.Usuario;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Acceso a la tabla usuario. La contraseña se guarda como hash bcrypt generado
 * por PostgreSQL (pgcrypto): crypt(clave, gen_salt('bf')). Nunca se lee de vuelta.
 */
@Repository
public class UsuarioRepositorio {

    private static final RowMapper<Usuario> MAPPER = (rs, i) -> new Usuario(
            rs.getInt("id_usuario"), rs.getString("correo"), rs.getString("nombres"), rs.getString("apellidos"),
            rs.getString("telefono"), rs.getInt("intentos_fallidos"), rs.getBoolean("bloqueado"),
            rs.getObject("fecha_registro", LocalDateTime.class));

    private static final String COLUMNAS = "SELECT id_usuario, correo, nombres, apellidos, telefono, "
            + "intentos_fallidos, bloqueado, fecha_registro FROM usuario ";

    private final JdbcTemplate jdbc;

    public UsuarioRepositorio(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Usuario> listar() {
        return jdbc.query(COLUMNAS + "ORDER BY id_usuario", MAPPER);
    }

    public Optional<Usuario> buscar(int id) {
        return jdbc.query(COLUMNAS + "WHERE id_usuario = ?", MAPPER, id).stream().findFirst();
    }

    public Optional<Usuario> buscarPorCorreo(String correo) {
        return jdbc.query(COLUMNAS + "WHERE lower(correo) = lower(?)", MAPPER, correo).stream().findFirst();
    }

    /** Inserta el usuario con la contraseña ya convertida en hash por la BD. Devuelve el id generado. */
    public int crear(String correo, String contrasena, String nombres, String apellidos, String telefono) {
        // El CHECK chk_usr_pass (>= 8) se aplica sobre el hash; por eso la longitud
        // de la contraseña en claro se valida en el servicio antes de llamar aquí.
        return jdbc.queryForObject(
                "INSERT INTO usuario (correo, contrasena, nombres, apellidos, telefono) "
                        + "VALUES (lower(?), crypt(?, gen_salt('bf')), ?, ?, ?) RETURNING id_usuario",
                Integer.class, correo, contrasena, nombres, apellidos, telefono);
    }

    public int actualizar(int id, String correo, String nombres, String apellidos, String telefono) {
        return jdbc.update("UPDATE usuario SET correo = lower(?), nombres = ?, apellidos = ?, telefono = ? "
                + "WHERE id_usuario = ?", correo, nombres, apellidos, telefono, id);
    }

    public int cambiarContrasena(int id, String contrasena) {
        return jdbc.update("UPDATE usuario SET contrasena = crypt(?, gen_salt('bf')) WHERE id_usuario = ?",
                contrasena, id);
    }

    public int eliminar(int id) {
        return jdbc.update("DELETE FROM usuario WHERE id_usuario = ?", id);
    }

    /** true si la contraseña en claro coincide con el hash guardado. */
    public boolean contrasenaCorrecta(int id, String contrasena) {
        Boolean ok = jdbc.queryForObject(
                "SELECT contrasena = crypt(?, contrasena) FROM usuario WHERE id_usuario = ?",
                Boolean.class, contrasena, id);
        return Boolean.TRUE.equals(ok);
    }

    /** Suma un intento fallido y bloquea la cuenta al llegar a 3 (RNF-02). Devuelve los intentos. */
    public int registrarIntentoFallido(int id) {
        return jdbc.queryForObject(
                "UPDATE usuario SET intentos_fallidos = LEAST(intentos_fallidos + 1, 3), "
                        + "bloqueado = (intentos_fallidos + 1 >= 3) WHERE id_usuario = ? RETURNING intentos_fallidos",
                Integer.class, id);
    }

    public void reiniciarIntentos(int id) {
        jdbc.update("UPDATE usuario SET intentos_fallidos = 0, bloqueado = FALSE WHERE id_usuario = ?", id);
    }

    /** Perfil del usuario: si es cliente devuelve id_cliente; si es empleado, id_empleado y roles. */
    public Map<String, Object> perfil(int idUsuario) {
        return jdbc.queryForMap(
                "SELECT (SELECT c.id_cliente FROM cliente c WHERE c.id_usuario = u.id_usuario)   AS id_cliente, "
                        + "       (SELECT e.id_empleado FROM empleado e WHERE e.id_usuario = u.id_usuario) AS id_empleado, "
                        + "       (SELECT string_agg(er.rol_asignado, ', ' ORDER BY er.rol_asignado) "
                        + "        FROM empleado e JOIN empleado_rol er ON er.id_empleado = e.id_empleado "
                        + "        WHERE e.id_usuario = u.id_usuario) AS roles "
                        + "FROM usuario u WHERE u.id_usuario = ?", idUsuario);
    }
}
