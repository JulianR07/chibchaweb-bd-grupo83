package co.edu.udistrital.chibchaweb.modelo;

import java.time.LocalDateTime;

/** Fila de la tabla usuario SIN la contraseña (nunca se devuelve el hash). */
public record Usuario(Integer idUsuario, String correo, String nombres, String apellidos, String telefono,
                      Integer intentosFallidos, Boolean bloqueado, LocalDateTime fechaRegistro) { }
