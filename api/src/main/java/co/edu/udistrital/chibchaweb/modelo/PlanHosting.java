package co.edu.udistrital.chibchaweb.modelo;

import java.math.BigDecimal;

/** Fila de la tabla plan_hosting. precio = valor mensual. */
public record PlanHosting(Integer numPlan, String nombre, String descripcion, BigDecimal precio) { }
