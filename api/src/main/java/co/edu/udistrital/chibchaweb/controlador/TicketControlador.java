package co.edu.udistrital.chibchaweb.controlador;

import co.edu.udistrital.chibchaweb.dto.Peticiones.CerrarTicketRequest;
import co.edu.udistrital.chibchaweb.dto.Peticiones.ReportarTicketRequest;
import co.edu.udistrital.chibchaweb.dto.Peticiones.TicketRequest;
import co.edu.udistrital.chibchaweb.error.ApiException;
import co.edu.udistrital.chibchaweb.error.Validar;
import co.edu.udistrital.chibchaweb.modelo.Sesion;
import co.edu.udistrital.chibchaweb.modelo.Ticket;
import co.edu.udistrital.chibchaweb.seguridad.SeguridadInterceptor;
import co.edu.udistrital.chibchaweb.repositorio.TicketRepositorio;
import co.edu.udistrital.chibchaweb.servicio.TicketServicio;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** CRUD de tickets (R2) + reportar, escalar y cerrar (R5). */
@RestController
@RequestMapping("/tickets")
public class TicketControlador {

    private final TicketRepositorio repo;
    private final TicketServicio servicio;

    public TicketControlador(TicketRepositorio repo, TicketServicio servicio) {
        this.repo = repo;
        this.servicio = servicio;
    }

    /** RF-18: ?prioridad=1|2|3 filtra por nivel de servicio; ?estado=Abierto|En progreso|Cerrado. */
    @GetMapping
    public List<Ticket> listar(@RequestParam(required = false) Integer prioridad,
                               @RequestParam(required = false) String estado) {
        return repo.listar(prioridad, estado);
    }

    @GetMapping("/{id}")
    public Ticket obtener(@PathVariable int id) {
        return repo.buscar(id).orElseThrow(() -> ApiException.noEncontrado("Ticket", id));
    }

    @PostMapping
    public ResponseEntity<Ticket> crear(@RequestBody TicketRequest r) {
        int id = repo.crear(Validar.requerido(r.idSitio(), "id_sitio"), r.idTecnico(),
                r.estado() == null ? "Abierto" : r.estado(), r.prioridad() == null ? 1 : r.prioridad(),
                Validar.texto(r.titulo(), "titulo"), Validar.texto(r.descripcion(), "descripcion"), r.observaciones());
        return ResponseEntity.status(HttpStatus.CREATED).body(repo.buscar(id).orElseThrow());
    }

    @PutMapping("/{id}")
    public Ticket actualizar(@PathVariable int id, @RequestBody TicketRequest r) {
        int filas = repo.actualizar(id, Validar.requerido(r.idSitio(), "id_sitio"), r.idTecnico(),
                Validar.texto(r.estado(), "estado"), Validar.requerido(r.prioridad(), "prioridad"),
                Validar.texto(r.titulo(), "titulo"), Validar.texto(r.descripcion(), "descripcion"), r.observaciones());
        if (filas == 0) throw ApiException.noEncontrado("Ticket", id);
        return repo.buscar(id).orElseThrow();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable int id) {
        if (repo.eliminar(id) == 0) throw ApiException.noEncontrado("Ticket", id);
        return ResponseEntity.noContent().build();
    }

    /** R5-6 · RF-15: el cliente reporta un problema de uno de sus sitios. */
    @PostMapping("/reportar")
    public ResponseEntity<Ticket> reportar(@RequestBody ReportarTicketRequest r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.reportar(r));
    }

    /** R5-7 · RF-20: escala al siguiente nivel de servicio. */
    @PutMapping("/{id}/escalar")
    public Ticket escalar(@PathVariable int id) {
        return servicio.escalar(id);
    }

    /** R5-8 · RF-21: cierra el ticket con observaciones. */
    @PutMapping("/{id}/cerrar")
    public Ticket cerrar(@PathVariable int id, @RequestBody CerrarTicketRequest r,
                         @RequestAttribute(SeguridadInterceptor.ATRIBUTO) Sesion s) {
        // El técnico que cierra es el que inició sesión; el Administrador puede indicar otro.
        Integer tecnico = s.roles().contains("Servicio Técnico") ? s.idEmpleado() : r.idTecnico();
        return servicio.cerrar(id, new CerrarTicketRequest(tecnico, r.observaciones()));
    }

    /** Panel de servicio técnico: tickets con el sitio, el cliente y el técnico asignado. */
    @GetMapping("/detalle")
    public List<Map<String, Object>> detalle(@RequestParam(required = false) Integer prioridad,
                                             @RequestParam(required = false) String estado) {
        return repo.listarDetalle(prioridad, estado);
    }
}
