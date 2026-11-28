package co.edu.udistrital.chibchaweb.modelo;

import java.time.LocalDateTime;

/** Fila de la tabla sitio_web. */
public record SitioWeb(Integer idSitio, Integer idCliente, String url, String plataforma, String planPago,
                       Integer numPlan, Integer numReferencia, LocalDateTime fechaAlta) { }
