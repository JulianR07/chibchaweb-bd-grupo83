package co.edu.udistrital.chibchaweb.servicio;

import co.edu.udistrital.chibchaweb.dto.Peticiones.ContratarHostingRequest;
import co.edu.udistrital.chibchaweb.error.ApiException;
import co.edu.udistrital.chibchaweb.error.Validar;
import co.edu.udistrital.chibchaweb.repositorio.ClienteRepositorio;
import co.edu.udistrital.chibchaweb.repositorio.PlanRepositorio;
import co.edu.udistrital.chibchaweb.repositorio.SitioRepositorio;
import co.edu.udistrital.chibchaweb.repositorio.SolicitudRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/** R5-3 · CASO DE USO PRINCIPAL: contratar hosting (RF-06, RF-08, RF-13). */
@Service
public class HostingServicio {

    private final ClienteRepositorio clientes;
    private final PlanRepositorio planes;
    private final SolicitudRepositorio solicitudes;
    private final SitioRepositorio sitios;

    public HostingServicio(ClienteRepositorio clientes, PlanRepositorio planes,
                           SolicitudRepositorio solicitudes, SitioRepositorio sitios) {
        this.clientes = clientes;
        this.planes = planes;
        this.solicitudes = solicitudes;
        this.sitios = sitios;
    }

    /**
     * Pasos (todos en UNA transacción):
     *  1. Valida que el cliente exista y que su tarjeta no esté vencida (RF-08, RN-09).
     *  2. Valida que el plan exista y calcula el monto: precio mensual x meses (fn_monto_hosting).
     *  3. INSERT solicitud_cliente (tipo HOSTING).
     *  4. INSERT solicitud_accion ('Hosting').
     *  5. INSERT sitio_web enlazado a la solicitud  -> si la URL ya existe, falla uq_sitio_url.
     *  6. INSERT solicitud_cobro con estado PENDIENTE (RN-11).
     * Si cualquier paso falla, PostgreSQL hace ROLLBACK y no queda nada a medias
     * (ni la solicitud del paso 3 ni la acción del paso 4).
     */
    @Transactional
    public Map<String, Object> contratar(ContratarHostingRequest r) {
        int idCliente = Validar.requerido(r.idCliente(), "id_cliente");
        int numPlan = Validar.requerido(r.numPlan(), "num_plan");
        String url = Validar.texto(r.url(), "url");
        String plataforma = Validar.texto(r.plataforma(), "plataforma");
        String planPago = Validar.texto(r.planPago(), "plan_pago");

        LocalDate expiracion = clientes.expiracionTarjeta(idCliente)
                .orElseThrow(() -> ApiException.noEncontrado("Cliente", idCliente));
        if (expiracion.isBefore(LocalDate.now())) {
            throw ApiException.invalido("La tarjeta de crédito del cliente está vencida (" + expiracion
                    + "). Actualícela antes de contratar (RF-08)");
        }
        planes.buscar(numPlan).orElseThrow(() -> ApiException.noEncontrado("Plan de hosting", numPlan));
        BigDecimal monto = planes.montoHosting(numPlan, planPago);
        if (monto == null) {
            throw ApiException.invalido("El plan de pago debe ser mensual, trimestral, semestral o anual (RN-07)");
        }

        int numReferencia = solicitudes.crearHosting(idCliente, numPlan);                   // paso 3
        solicitudes.registrarAccion(numReferencia, "Hosting");                              // paso 4
        int idSitio = sitios.crear(idCliente, url, plataforma, planPago, numPlan, numReferencia); // paso 5
        int numCobro = solicitudes.crearCobro(numReferencia, monto);                        // paso 6

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("mensaje", "Hosting contratado. Se generó el cobro " + numCobro + " en estado PENDIENTE");
        res.put("num_referencia", numReferencia);
        res.put("id_sitio", idSitio);
        res.put("num_solicitud_cobro", numCobro);
        res.put("monto", monto);
        return res;
    }
}
