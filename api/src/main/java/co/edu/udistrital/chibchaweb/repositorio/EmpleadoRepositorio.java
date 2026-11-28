package co.edu.udistrital.chibchaweb.repositorio;

import co.edu.udistrital.chibchaweb.modelo.Empleado;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** Acceso a empleado y empleado_rol (atributo multivaluado). */
@Repository
public class EmpleadoRepositorio {

    private static final RowMapper<Empleado> MAPPER = (rs, i) -> {
        String roles = rs.getString("roles");
        return new Empleado(rs.getInt("id_empleado"), rs.getInt("id_usuario"), rs.getString("nombres"),
                rs.getString("apellidos"), rs.getString("correo"), rs.getString("telefono"),
                rs.getString("cedula"), rs.getInt("edad"),
                roles == null ? List.of() : Arrays.asList(roles.split("\\|")));
    };

    private static final String CONSULTA = "SELECT e.id_empleado, e.id_usuario, u.nombres, u.apellidos, u.correo, "
            + "u.telefono, e.cedula, e.edad, "
            + "(SELECT string_agg(er.rol_asignado, '|' ORDER BY er.rol_asignado) FROM empleado_rol er "
            + " WHERE er.id_empleado = e.id_empleado) AS roles "
            + "FROM empleado e JOIN usuario u ON u.id_usuario = e.id_usuario ";

    private final JdbcTemplate jdbc;

    public EmpleadoRepositorio(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Empleado> listar() {
        return jdbc.query(CONSULTA + "ORDER BY e.id_empleado", MAPPER);
    }

    public Optional<Empleado> buscar(int id) {
        return jdbc.query(CONSULTA + "WHERE e.id_empleado = ?", MAPPER, id).stream().findFirst();
    }

    public int crear(int idUsuario, String cedula, int edad) {
        return jdbc.queryForObject("INSERT INTO empleado (id_usuario, cedula, edad) VALUES (?, ?, ?) "
                + "RETURNING id_empleado", Integer.class, idUsuario, cedula, edad);
    }

    public void asignarRol(int idEmpleado, String rol) {
        jdbc.update("INSERT INTO empleado_rol (id_empleado, rol_asignado) VALUES (?, ?)", idEmpleado, rol);
    }

    /** true si el empleado existe y tiene el rol 'Servicio Técnico'. */
    public boolean esTecnico(int idEmpleado) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM empleado_rol WHERE id_empleado = ? "
                + "AND rol_asignado = 'Servicio Técnico'", Integer.class, idEmpleado);
        return n != null && n > 0;
    }
}
