package co.edu.udistrital.chibchaweb.controlador;

import co.edu.udistrital.chibchaweb.error.ApiException;
import co.edu.udistrital.chibchaweb.repositorio.ReporteRepositorio;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Reportes: subconsultas (R3) y vistas (R4). */
@RestController
@RequestMapping("/reportes")
public class ReporteControlador {

    private final ReporteRepositorio repo;

    public ReporteControlador(ReporteRepositorio repo) {
        this.repo = repo;
    }

    /** R3 · NOT EXISTS (P6) */
    @GetMapping("/clientes-sin-tickets")
    public List<Map<String, Object>> clientesSinTickets() {
        return repo.clientesSinTickets();
    }

    /** R3 · IN + subconsulta escalar (P4) */
    @GetMapping("/cobros-pendientes")
    public List<Map<String, Object>> cobrosPendientes(@RequestParam(defaultValue = "30") int dias) {
        if (dias < 0) throw ApiException.invalido("El parámetro 'dias' no puede ser negativo");
        return repo.cobrosPendientes(dias);
    }

    /** R3 · subconsulta en FROM (P5) */
    @GetMapping("/tiempo-resolucion")
    public List<Map<String, Object>> tiempoResolucion() {
        return repo.tiempoResolucion();
    }

    /** R3 · subconsulta escalar con AVG en el WHERE */
    @GetMapping("/clientes-sobre-promedio-tickets")
    public List<Map<String, Object>> clientesSobrePromedio() {
        return repo.clientesSobrePromedioTickets();
    }

    /** R4 · vista v_reporte_tickets_cliente (P10) */
    @GetMapping("/tickets-por-cliente")
    public List<Map<String, Object>> ticketsPorCliente() {
        return repo.ticketsPorCliente();
    }

    /** R4 · vista v_cobros_por_plan_pago (P7) */
    @GetMapping("/cobros-por-plan-pago")
    public List<Map<String, Object>> cobrosPorPlanPago() {
        return repo.cobrosPorPlanPago();
    }

    /** P8 */
    @GetMapping("/top-registradores")
    public List<Map<String, Object>> topRegistradores() {
        return repo.topRegistradores();
    }
}
