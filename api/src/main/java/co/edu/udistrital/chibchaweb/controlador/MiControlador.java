package co.edu.udistrital.chibchaweb.controlador;

import co.edu.udistrital.chibchaweb.dto.Peticiones.ContratarHostingRequest;
import co.edu.udistrital.chibchaweb.dto.Peticiones.MiDominioRequest;
import co.edu.udistrital.chibchaweb.dto.Peticiones.MiHostingRequest;
import co.edu.udistrital.chibchaweb.dto.Peticiones.MiPerfilRequest;
import co.edu.udistrital.chibchaweb.dto.Peticiones.MiTicketRequest;
import co.edu.udistrital.chibchaweb.dto.Peticiones.ReportarTicketRequest;
import co.edu.udistrital.chibchaweb.dto.Peticiones.SolicitudDominioRequest;
import co.edu.udistrital.chibchaweb.modelo.ClientePublico;
import co.edu.udistrital.chibchaweb.modelo.Sesion;
import co.edu.udistrital.chibchaweb.modelo.Ticket;
import co.edu.udistrital.chibchaweb.repositorio.ClienteRepositorio;
import co.edu.udistrital.chibchaweb.repositorio.SolicitudRepositorio;
import co.edu.udistrital.chibchaweb.repositorio.TicketRepositorio;
import co.edu.udistrital.chibchaweb.seguridad.SeguridadInterceptor;
import co.edu.udistrital.chibchaweb.servicio.DominioServicio;
import co.edu.udistrital.chibchaweb.servicio.HostingServicio;
import co.edu.udistrital.chibchaweb.servicio.PerfilServicio;
import co.edu.udistrital.chibchaweb.servicio.TicketServicio;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Portal del CLIENTE. Todas las rutas usan el id_cliente de la SESIÓN, así un cliente
 * solo puede ver y modificar su propia información (no puede pedir la de otro).
 */
@RestController
@RequestMapping("/mi")
public class MiControlador {

    private final ClienteRepositorio clientes;
    private final SolicitudRepositorio solicitudes;
    private final TicketRepositorio tickets;
    private final HostingServicio hosting;
    private final DominioServicio dominios;
    private final TicketServicio ticketServicio;
    private final PerfilServicio perfil;

    public MiControlador(ClienteRepositorio clientes, SolicitudRepositorio solicitudes, TicketRepositorio tickets,
                         HostingServicio hosting, DominioServicio dominios, TicketServicio ticketServicio,
                         PerfilServicio perfil) {
        this.clientes = clientes;
        this.solicitudes = solicitudes;
        this.tickets = tickets;
        this.hosting = hosting;
        this.dominios = dominios;
        this.ticketServicio = ticketServicio;
        this.perfil = perfil;
    }

    @GetMapping("/perfil")
    public ClientePublico verPerfil(@RequestAttribute(SeguridadInterceptor.ATRIBUTO) Sesion s) {
        return clientes.buscar(s.idCliente()).orElseThrow();
    }

    @PutMapping("/perfil")
    public ClientePublico actualizarPerfil(@RequestAttribute(SeguridadInterceptor.ATRIBUTO) Sesion s,
                                           @RequestBody MiPerfilRequest r) {
        return perfil.actualizar(s, r);
    }

    @GetMapping("/sitios")
    public List<Map<String, Object>> sitios(@RequestAttribute(SeguridadInterceptor.ATRIBUTO) Sesion s) {
        return clientes.sitiosDelCliente(s.idCliente());
    }

    /** R5-3 · Caso de uso principal desde el portal del cliente. */
    @PostMapping("/hosting")
    public ResponseEntity<Map<String, Object>> contratar(@RequestAttribute(SeguridadInterceptor.ATRIBUTO) Sesion s,
                                                         @RequestBody MiHostingRequest r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(hosting.contratar(
                new ContratarHostingRequest(s.idCliente(), r.url(), r.numPlan(), r.plataforma(), r.planPago())));
    }

    @GetMapping("/solicitudes")
    public List<Map<String, Object>> misSolicitudes(@RequestAttribute(SeguridadInterceptor.ATRIBUTO) Sesion s) {
        return solicitudes.listar(s.idCliente(), null);
    }

    /** R5-4 · La solicitud queda "en espera" (PENDIENTE) hasta que responda el registrador. */
    @PostMapping("/dominios")
    public ResponseEntity<Map<String, Object>> solicitarDominio(@RequestAttribute(SeguridadInterceptor.ATRIBUTO) Sesion s,
                                                                @RequestBody MiDominioRequest r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                dominios.solicitar(new SolicitudDominioRequest(s.idCliente(), r.dominio(), r.tipo())));
    }

    /** R5-5 · Consulta la respuesta del registrador (aceptada o rechazada al azar). */
    @PostMapping("/solicitudes/{ref}/respuesta")
    public Map<String, Object> respuesta(@RequestAttribute(SeguridadInterceptor.ATRIBUTO) Sesion s,
                                         @PathVariable int ref) {
        return dominios.resolver(ref, s.idCliente());
    }

    @GetMapping("/cobros")
    public List<Map<String, Object>> misCobros(@RequestAttribute(SeguridadInterceptor.ATRIBUTO) Sesion s) {
        return solicitudes.listarCobros(null, s.idCliente());
    }

    @GetMapping("/tickets")
    public List<Map<String, Object>> misTickets(@RequestAttribute(SeguridadInterceptor.ATRIBUTO) Sesion s) {
        return tickets.listarPorCliente(s.idCliente());
    }

    /** R5-6 · Reportar un problema de uno de MIS sitios. */
    @PostMapping("/tickets")
    public ResponseEntity<Ticket> reportar(@RequestAttribute(SeguridadInterceptor.ATRIBUTO) Sesion s,
                                           @RequestBody MiTicketRequest r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ticketServicio.reportar(
                new ReportarTicketRequest(s.idCliente(), r.idSitio(), r.titulo(), r.descripcion())));
    }
}
