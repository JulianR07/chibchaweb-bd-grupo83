package co.edu.udistrital.chibchaweb.modelo;

import java.util.List;

/** Empleado con los datos de su usuario y la lista de roles (empleado_rol). */
public record Empleado(Integer idEmpleado, Integer idUsuario, String nombres, String apellidos, String correo,
                       String telefono, String cedula, Integer edad, List<String> roles) { }
