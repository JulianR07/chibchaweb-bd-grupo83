package co.edu.udistrital.chibchaweb.servicio;

import co.edu.udistrital.chibchaweb.dto.Peticiones.CerrarTicketRequest;
import co.edu.udistrital.chibchaweb.dto.Peticiones.ReportarTicketRequest;
import co.edu.udistrital.chibchaweb.error.ApiException;
import co.edu.udistrital.chibchaweb.error.Validar;
import co.edu.udistrital.chibchaweb.modelo.Ticket;
import co.edu.udistrital.chibchaweb.repositorio.EmpleadoRepositorio;
import co.edu.udistrital.chibchaweb.repositorio.SitioRepositorio;
import co.edu.udistrital.chibchaweb.repositorio.TicketRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** R5-6 Reportar, R5-7 Escalar y R5-8 Cerrar tickets de soporte. */
@Service
public class TicketServicio {

    private final TicketRepositorio tickets;
    private final SitioRepositorio sitios;
    private final EmpleadoRepositorio empleados;

    public TicketServicio(TicketRepositorio tickets, SitioRepositorio sitios, EmpleadoRepositorio empleados) {
        this.tickets = tickets;
        this.sitios = sitios;
        this.empleados = empleados;
    }

    /** R5-6 · RF-15, RN-15: el cliente reporta un problema sobre uno de SUS sitios. Nivel inicial 1. */
    @Transactional
    public Ticket reportar(ReportarTicketRequest r) {
        int idCliente = Validar.requerido(r.idCliente(), "id_cliente");
        int idSitio = Validar.requerido(r.idSitio(), "id_sitio");
        if (!sitios.perteneceACliente(idSitio, idCliente)) {
            throw ApiException.invalido("El sitio " + idSitio + " no existe o no pertenece al cliente " + idCliente);
        }
        int id = tickets.crear(idSitio, null, "Abierto", 1, Validar.texto(r.titulo(), "titulo"),
                Validar.texto(r.descripcion(), "descripcion"), null);
        return tickets.buscar(id).orElseThrow();
    }

    /** R5-7 · RF-20: sube el ticket al siguiente nivel de servicio (máximo 3). */
    @Transactional
    public Ticket escalar(int idTicket) {
        Ticket t = tickets.buscar(idTicket).orElseThrow(() -> ApiException.noEncontrado("Ticket", idTicket));
        if ("Cerrado".equals(t.estado())) {
            throw ApiException.conflicto("El ticket " + idTicket + " está cerrado y no puede escalarse");
        }
        if (t.prioridad() >= 3) {
            throw ApiException.conflicto("El ticket " + idTicket + " ya está en el nivel máximo de servicio (3)");
        }
        tickets.escalar(idTicket);
        return tickets.buscar(idTicket).orElseThrow();
    }

    /** R5-8 · RF-21: cierra el ticket con observaciones; el trigger registra fecha_cierre. */
    @Transactional
    public Ticket cerrar(int idTicket, CerrarTicketRequest r) {
        Ticket t = tickets.buscar(idTicket).orElseThrow(() -> ApiException.noEncontrado("Ticket", idTicket));
        if ("Cerrado".equals(t.estado())) {
            throw ApiException.conflicto("El ticket " + idTicket + " ya está cerrado");
        }
        String obs = Validar.texto(r.observaciones(), "observaciones");
        if (r.idTecnico() != null && !empleados.esTecnico(r.idTecnico())) {
            throw ApiException.invalido("El empleado " + r.idTecnico() + " no tiene el rol Servicio Técnico");
        }
        tickets.cerrar(idTicket, r.idTecnico(), obs);
        return tickets.buscar(idTicket).orElseThrow();
    }
}
