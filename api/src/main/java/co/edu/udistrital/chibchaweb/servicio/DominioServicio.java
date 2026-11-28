package co.edu.udistrital.chibchaweb.servicio;

import co.edu.udistrital.chibchaweb.dto.Peticiones.SolicitudDominioRequest;
import co.edu.udistrital.chibchaweb.error.ApiException;
import co.edu.udistrital.chibchaweb.error.Validar;
import co.edu.udistrital.chibchaweb.modelo.Registrador;
import co.edu.udistrital.chibchaweb.repositorio.ClienteRepositorio;
import co.edu.udistrital.chibchaweb.repositorio.RegistradorRepositorio;
import co.edu.udistrital.chibchaweb.repositorio.SolicitudRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** R5-4 Solicitar dominio y R5-5 Enviar solicitud al registrador. */
@Service
public class DominioServicio {

    /** Tarifas del servicio de dominio (COP). */
    private static final BigDecimal TARIFA_REGISTRO = new BigDecimal("45000.00");
    private static final BigDecimal TARIFA_TRANSFERENCIA = new BigDecimal("30000.00");

    private final ClienteRepositorio clientes;
    private final SolicitudRepositorio solicitudes;
    private final RegistradorRepositorio registradores;

    public DominioServicio(ClienteRepositorio clientes, SolicitudRepositorio solicitudes,
                           RegistradorRepositorio registradores) {
        this.clientes = clientes;
        this.solicitudes = solicitudes;
        this.registradores = registradores;
    }

    /**
     * R5-4 · RF-09, RF-10, RF-11, RF-14: crea la solicitud de registro o transferencia
     * de un dominio y su cobro. Valida: tipo (RN-12), un solo trámite activo por
     * dominio (RN-13) y, para Registro, que el dominio no esté ya registrado.
     * Inserta en solicitud_cliente, solicitud_accion y solicitud_cobro en una transacción.
     */
    @Transactional
    public Map<String, Object> solicitar(SolicitudDominioRequest r) {
        int idCliente = Validar.requerido(r.idCliente(), "id_cliente");
        String dominio = Validar.texto(r.dominio(), "dominio").toLowerCase();
        String tipo = Validar.texto(r.tipo(), "tipo");
        if (!tipo.equals("Registro") && !tipo.equals("Transferencia")) {
            throw ApiException.invalido("El tipo debe ser 'Registro' o 'Transferencia' (RN-12)");
        }
        LocalDate expiracion = clientes.expiracionTarjeta(idCliente)
                .orElseThrow(() -> ApiException.noEncontrado("Cliente", idCliente));
        if (expiracion.isBefore(LocalDate.now())) {
            throw ApiException.invalido("La tarjeta de crédito del cliente está vencida (RF-08)");
        }
        if (solicitudes.dominioConSolicitudActiva(dominio)) {
            throw ApiException.conflicto("El dominio " + dominio + " ya tiene una solicitud pendiente (RN-13)");
        }
        if (tipo.equals("Registro") && solicitudes.dominioYaRegistrado(dominio)) {
            throw ApiException.conflicto("El dominio " + dominio
                    + " ya está registrado; si es suyo, solicite una Transferencia (RF-11)");
        }

        BigDecimal monto = tipo.equals("Registro") ? TARIFA_REGISTRO : TARIFA_TRANSFERENCIA;
        int numReferencia = solicitudes.crearDominio(idCliente, dominio);
        solicitudes.registrarAccion(numReferencia, tipo);
        int numCobro = solicitudes.crearCobro(numReferencia, monto);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("mensaje", "Solicitud de " + tipo.toLowerCase() + " de " + dominio + " creada");
        res.put("num_referencia", numReferencia);
        res.put("num_solicitud_cobro", numCobro);
        res.put("monto", monto);
        return res;
    }

    /**
     * R5-5 · RF-12, RN-14: valida la solicitud, genera el XML y registra el envío.
     * Solo se envía si está PENDIENTE, tiene cobro asociado no rechazado y el
     * registrador está activo. Actualiza solicitud_cliente y agrega dos acciones.
     */
    @Transactional
    public Map<String, Object> enviar(int numReferencia, Integer idRegistrador) {
        int idReg = Validar.requerido(idRegistrador, "id_registrador");
        Map<String, Object> sol = solicitudes.buscar(numReferencia)
                .orElseThrow(() -> ApiException.noEncontrado("Solicitud", numReferencia));
        if (!"DOMINIO".equals(sol.get("tipo"))) {
            throw ApiException.invalido("La solicitud " + numReferencia + " no es de dominio");
        }
        if (!"PENDIENTE".equals(sol.get("estado"))) {
            throw ApiException.conflicto("La solicitud ya está en estado " + sol.get("estado"));
        }
        if (sol.get("num_solicitud") == null || "RECHAZADO".equals(sol.get("estado_cobro"))) {
            throw ApiException.conflicto("La solicitud no tiene un cobro válido asociado (RN-14)");
        }
        Registrador reg = registradores.buscar(idReg)
                .orElseThrow(() -> ApiException.noEncontrado("Registrador", idReg));
        if (!Boolean.TRUE.equals(reg.activo())) {
            throw ApiException.conflicto("El registrador " + reg.nombre() + " no está activo");
        }

        solicitudes.registrarAccion(numReferencia, "Validación");
        solicitudes.marcarEnviada(numReferencia, idReg);
        solicitudes.registrarAccion(numReferencia, "Envío al registrador");

        String accion = String.valueOf(sol.get("acciones")).contains("Transferencia") ? "transferencia" : "registro";
        Map<String, Object> contacto = clientes.datosContacto(((Number) sol.get("id_cliente")).intValue());
        String xml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                + "<solicitudDominio referencia=\"" + numReferencia + "\" tipo=\"" + accion + "\">\n"
                + "  <dominio>" + esc(sol.get("dominio")) + "</dominio>\n"
                + "  <titular>\n"
                + "    <nombre>" + esc(contacto.get("nombre")) + "</nombre>\n"
                + "    <correo>" + esc(contacto.get("correo")) + "</correo>\n"
                + "    <telefono>" + esc(contacto.get("telefono")) + "</telefono>\n"
                + "    <direccion>" + esc(contacto.get("direccion")) + "</direccion>\n"
                + "    <pais>" + esc(contacto.get("pais_nacimiento")) + "</pais>\n"
                + "  </titular>\n"
                + "  <registrador id=\"" + reg.idRegistrador() + "\">" + esc(reg.nombre()) + "</registrador>\n"
                + "  <fechaEnvio>" + LocalDateTime.now().withNano(0) + "</fechaEnvio>\n"
                + "</solicitudDominio>";

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("mensaje", "Solicitud enviada a " + reg.nombre());
        res.put("num_referencia", numReferencia);
        res.put("xml", xml);
        return res;
    }

    /** Probabilidad (en %) de que el registrador acepte la solicitud en la simulación. */
    private static final int PROBABILIDAD_ACEPTACION = 70;
    private final Random azar = new Random();

    /**
     * Simula la respuesta del registrador para una solicitud de dominio "en espera" (PENDIENTE).
     * Se elige al azar un registrador activo y, con probabilidad del 70 %, ACEPTA:
     * se ejecuta el envío (RF-12, XML). Si RECHAZA: la solicitud queda RECHAZADA, su cobro
     * pasa a RECHAZADO y se registra la acción 'Rechazo del registrador'. Todo en una transacción.
     * idClienteDueno: si no es null, la solicitud debe pertenecer a ese cliente (portal del cliente).
     */
    @Transactional
    public Map<String, Object> resolver(int numReferencia, Integer idClienteDueno) {
        Map<String, Object> sol = solicitudes.buscar(numReferencia)
                .filter(s -> idClienteDueno == null || idClienteDueno.equals(((Number) s.get("id_cliente")).intValue()))
                .orElseThrow(() -> ApiException.noEncontrado("Solicitud", numReferencia));
        if (!"DOMINIO".equals(sol.get("tipo"))) {
            throw ApiException.invalido("La solicitud " + numReferencia + " no es de dominio");
        }
        if (!"PENDIENTE".equals(sol.get("estado"))) {
            throw ApiException.conflicto("La solicitud ya fue respondida: " + sol.get("estado"));
        }
        List<Registrador> activos = registradores.activos();
        if (activos.isEmpty()) {
            throw ApiException.conflicto("No hay registradores activos en este momento");
        }
        Registrador reg = activos.get(azar.nextInt(activos.size()));

        if (azar.nextInt(100) < PROBABILIDAD_ACEPTACION) {
            Map<String, Object> res = enviar(numReferencia, reg.idRegistrador());
            res.put("resultado", "ACEPTADA");
            res.put("mensaje", "¡Aceptada! " + reg.nombre() + " aprobó el dominio " + sol.get("dominio"));
            return res;
        }
        solicitudes.registrarAccion(numReferencia, "Validación");
        solicitudes.marcarRechazada(numReferencia, reg.idRegistrador());
        solicitudes.registrarAccion(numReferencia, "Rechazo del registrador");
        solicitudes.rechazarCobro(numReferencia);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("resultado", "RECHAZADA");
        res.put("mensaje", reg.nombre() + " rechazó el dominio " + sol.get("dominio")
                + ": no está disponible. El cobro fue anulado; puede intentar con otro nombre.");
        res.put("num_referencia", numReferencia);
        return res;
    }

    private static String esc(Object valor) {
        return String.valueOf(valor).replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
