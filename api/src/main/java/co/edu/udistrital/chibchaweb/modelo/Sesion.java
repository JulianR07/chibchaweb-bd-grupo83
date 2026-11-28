package co.edu.udistrital.chibchaweb.modelo;

import java.util.List;

/**
 * Sesión activa (fila de la tabla sesion + datos del usuario).
 * roles: para un cliente es ["CLIENTE"]; para un empleado, sus filas de empleado_rol.
 */
public record Sesion(String token, int idUsuario, String nombre, String correo,
                     Integer idCliente, Integer idEmpleado, List<String> roles) {

    public static final String CLIENTE = "CLIENTE";
    public static final String ADMIN = "Administrador";

    public boolean tieneAlguno(java.util.Collection<String> permitidos) {
        return roles.contains(ADMIN) || roles.stream().anyMatch(permitidos::contains);
    }

    public boolean esCliente() {
        return idCliente != null;
    }
}
