package co.edu.udistrital.chibchaweb.modelo;

import java.time.LocalDate;

/** Fila de la vista v_clientes_publico: cliente sin datos sensibles de la tarjeta. */
public record ClientePublico(Integer idCliente, Integer idUsuario, String nombres, String apellidos,
                             String correo, String telefono, String paisNacimiento, String direccion,
                             String franquiciaTarjeta, String tarjeta, LocalDate tarjetaExpiracion) { }
