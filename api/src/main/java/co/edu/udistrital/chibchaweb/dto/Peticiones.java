package co.edu.udistrital.chibchaweb.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Cuerpos JSON que recibe la API. Gracias a SNAKE_CASE, el campo numPlan se
 * envía como "num_plan", idCliente como "id_cliente", etc.
 */
public final class Peticiones {

    private Peticiones() { }

    public record PlanRequest(Integer numPlan, String nombre, String descripcion, BigDecimal precio) { }

    public record RegistradorRequest(String nombre, String urlApi, Boolean activo) { }

    public record UsuarioRequest(String correo, String contrasena, String nombres, String apellidos, String telefono) { }

    /** numero_tarjeta, expiracion_tarjeta (AAAA-MM) y codigo_seguridad son opcionales en PUT. */
    public record ClienteRequest(Integer idUsuario, String paisNacimiento, String direccion, String numeroTarjeta,
                                 String expiracionTarjeta, String codigoSeguridad, String franquiciaTarjeta) { }

    public record SitioRequest(Integer idCliente, String url, String plataforma, String planPago, Integer numPlan) { }

    public record TicketRequest(Integer idSitio, Integer idTecnico, String estado, Integer prioridad,
                                String titulo, String descripcion, String observaciones) { }

    // ----- Funcionalidades de negocio (R5) -----

    public record RegistroClienteRequest(String nombres, String apellidos, String correo, String telefono,
                                         String contrasena, String paisNacimiento, String direccion,
                                         String numeroTarjeta, String expiracionTarjeta, String codigoSeguridad,
                                         String franquiciaTarjeta) { }

    public record LoginRequest(String correo, String contrasena) { }

    public record ContratarHostingRequest(Integer idCliente, String url, Integer numPlan, String plataforma,
                                          String planPago) { }

    /** tipo: "Registro" o "Transferencia" (RN-12). */
    public record SolicitudDominioRequest(Integer idCliente, String dominio, String tipo) { }

    public record EnvioRegistradorRequest(Integer idRegistrador) { }

    public record ReportarTicketRequest(Integer idCliente, Integer idSitio, String titulo, String descripcion) { }

    public record CerrarTicketRequest(Integer idTecnico, String observaciones) { }

    // ----- Portal del cliente (/mi): el id_cliente sale de la sesión, nunca del cuerpo -----

    public record MiHostingRequest(String url, Integer numPlan, String plataforma, String planPago) { }

    public record MiDominioRequest(String dominio, String tipo) { }

    public record MiTicketRequest(Integer idSitio, String titulo, String descripcion) { }

    /** Tarjeta y contraseña son opcionales: solo se cambian si vienen. */
    public record MiPerfilRequest(String nombres, String apellidos, String telefono, String paisNacimiento,
                                  String direccion, String numeroTarjeta, String expiracionTarjeta,
                                  String codigoSeguridad, String franquiciaTarjeta,
                                  String contrasenaActual, String contrasenaNueva) { }

    public record EmpleadoRequest(String correo, String contrasena, String nombres, String apellidos,
                                  String telefono, String cedula, Integer edad, List<String> roles) { }
}
