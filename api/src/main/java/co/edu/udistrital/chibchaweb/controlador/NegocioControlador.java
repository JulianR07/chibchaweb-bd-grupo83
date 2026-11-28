package co.edu.udistrital.chibchaweb.controlador;

import co.edu.udistrital.chibchaweb.dto.Peticiones.ContratarHostingRequest;
import co.edu.udistrital.chibchaweb.dto.Peticiones.EnvioRegistradorRequest;
import co.edu.udistrital.chibchaweb.dto.Peticiones.LoginRequest;
import co.edu.udistrital.chibchaweb.dto.Peticiones.RegistroClienteRequest;
import co.edu.udistrital.chibchaweb.dto.Peticiones.SolicitudDominioRequest;
import co.edu.udistrital.chibchaweb.error.ApiException;
import co.edu.udistrital.chibchaweb.modelo.Sesion;
import co.edu.udistrital.chibchaweb.repositorio.SolicitudRepositorio;
import co.edu.udistrital.chibchaweb.seguridad.SeguridadInterceptor;
import co.edu.udistrital.chibchaweb.servicio.AuthServicio;
import co.edu.udistrital.chibchaweb.servicio.DominioServicio;
import co.edu.udistrital.chibchaweb.servicio.HostingServicio;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Endpoints de las funcionalidades de negocio (R5): autenticación, hosting, dominios y cobros. */
@RestController
public class NegocioControlador {

    private final AuthServicio auth;
    private final HostingServicio hosting;
    private final DominioServicio dominios;
    private final SolicitudRepositorio solicitudes;

    public NegocioControlador(AuthServicio auth, HostingServicio hosting, DominioServicio dominios,
                              SolicitudRepositorio solicitudes) {
        this.auth = auth;
        this.hosting = hosting;
        this.dominios = dominios;
        this.solicitudes = solicitudes;
    }

    /** R5-1 · RF-01 */
    @PostMapping("/auth/registro")
    public ResponseEntity<Map<String, Object>> registro(@RequestBody RegistroClienteRequest r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(auth.registrarCliente(r));
    }

    /** R5-2 · RF-02, RNF-02 */
    @PostMapping("/auth/login")
    public Map<String, Object> login(@RequestBody LoginRequest r) {
        return auth.login(r);
    }

    /** Datos de la sesión actual (lo usa cada página para saber quién está conectado). */
    @GetMapping("/auth/yo")
    public Map<String, Object> yo(@RequestAttribute(SeguridadInterceptor.ATRIBUTO) Sesion s) {
        return AuthServicio.datosSesion(s);
    }

    /** Cierra la sesión (borra el token). */
    @PostMapping("/auth/logout")
    public ResponseEntity<Void> logout(@RequestAttribute(SeguridadInterceptor.ATRIBUTO) Sesion s) {
        auth.logout(s);
        return ResponseEntity.noContent().build();
    }

    /** Admin: simula la respuesta del registrador para una solicitud en espera (acepta o rechaza al azar). */
    @PostMapping("/dominios/solicitudes/{ref}/procesar")
    public Map<String, Object> procesar(@PathVariable int ref) {
        return dominios.resolver(ref, null);
    }

    /** R5-3 · CASO DE USO PRINCIPAL · RF-06, RF-08, RF-13 */
    @PostMapping("/hosting/contratar")
    public ResponseEntity<Map<String, Object>> contratar(@RequestBody ContratarHostingRequest r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(hosting.contratar(r));
    }

    /** R5-4 · RF-09, RF-10, RF-11, RF-14 */
    @PostMapping("/dominios/solicitudes")
    public ResponseEntity<Map<String, Object>> solicitarDominio(@RequestBody SolicitudDominioRequest r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(dominios.solicitar(r));
    }

    /** R5-5 · RF-12, RN-14 */
    @PostMapping("/dominios/solicitudes/{ref}/enviar")
    public Map<String, Object> enviarARegistrador(@PathVariable int ref, @RequestBody EnvioRegistradorRequest r) {
        return dominios.enviar(ref, r.idRegistrador());
    }

    /** Consulta de solicitudes (hosting y dominio) con sus acciones y su cobro. */
    @GetMapping("/solicitudes")
    public List<Map<String, Object>> listarSolicitudes(@RequestParam(name = "id_cliente", required = false) Integer idCliente,
                                                       @RequestParam(required = false) String tipo) {
        return solicitudes.listar(idCliente, tipo);
    }

    @GetMapping("/solicitudes/{ref}")
    public Map<String, Object> obtenerSolicitud(@PathVariable int ref) {
        return solicitudes.buscar(ref).orElseThrow(() -> ApiException.noEncontrado("Solicitud", ref));
    }

    /** Cobros, filtrables por ?estado=PENDIENTE|PAGADO|RECHAZADO */
    @GetMapping("/cobros")
    public List<Map<String, Object>> listarCobros(@RequestParam(required = false) String estado) {
        return solicitudes.listarCobros(estado, null);
    }

    /** Registra el pago de un cobro PENDIENTE (el trigger pone fecha_pago). */
    @PutMapping("/cobros/{id}/pagar")
    public Map<String, Object> pagar(@PathVariable int id) {
        if (solicitudes.pagarCobro(id) == 0) {
            throw ApiException.conflicto("El cobro " + id + " no existe o no está PENDIENTE");
        }
        return Map.of("mensaje", "Cobro " + id + " registrado como PAGADO");
    }
}
