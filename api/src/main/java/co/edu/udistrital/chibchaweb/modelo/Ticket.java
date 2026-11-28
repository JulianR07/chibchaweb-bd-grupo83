package co.edu.udistrital.chibchaweb.modelo;

import java.time.LocalDateTime;

/** Fila de la tabla ticket. */
public record Ticket(Integer idTicket, Integer idSitio, Integer idTecnico, String estado, Integer prioridad,
                     String titulo, String descripcion, String observaciones,
                     LocalDateTime fechaCreacion, LocalDateTime fechaCierre) { }
