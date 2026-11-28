package co.edu.udistrital.chibchaweb.seguridad;

import co.edu.udistrital.chibchaweb.error.ApiException;
import co.edu.udistrital.chibchaweb.modelo.Sesion;
import co.edu.udistrital.chibchaweb.repositorio.SesionRepositorio;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.List;
import java.util.Set;

/**
 * Control de acceso de la API. Antes de cada endpoint:
 *  1. Lee el token del encabezado "Authorization: Bearer <token>".
 *  2. Lo busca en la tabla sesion (vigente y usuario no bloqueado) -> 401 si no.
 *  3. Revisa la tabla de permisos REGLAS: el rol del usuario debe estar autorizado -> 403 si no.
 *  4. Deja la sesión en el atributo "sesion" de la petición para los controladores.
 * El Administrador puede acceder a todo, excepto al portal del cliente (/mi).
 */
@Component
public class SeguridadInterceptor implements HandlerInterceptor {

    public static final String ATRIBUTO = "sesion";

    /** Sin sesión. */
    private static final Set<String> PUBLICO = Set.of("PUBLICO");
    /** Cualquier usuario con sesión. */
    private static final Set<String> CUALQUIERA = Set.of("CUALQUIERA");
    private static final Set<String> CLIENTE = Set.of(Sesion.CLIENTE);
    private static final Set<String> TECNICO = Set.of("Servicio Técnico");
    private static final Set<String> RRHH = Set.of("Gestionador de Empleados");
    private static final Set<String> GEST_CLIENTES = Set.of("Gestionador de Clientes");
    private static final Set<String> GEST_USUARIOS = Set.of("Gestionador de Usuarios");
    private static final Set<String> CONTADOR = Set.of("Contador");

    /** Regla de permiso: método HTTP ("*" = cualquiera), patrón de URL y roles autorizados. */
    record Regla(String metodo, String patron, Set<String> roles) { }

    /** La primera regla que coincide decide. Lo que no está aquí es solo para el Administrador. */
    private static final List<Regla> REGLAS = List.of(
            new Regla("POST", "/auth/login", PUBLICO),
            new Regla("POST", "/auth/registro", PUBLICO),
            new Regla("GET", "/planes", PUBLICO),
            new Regla("GET", "/planes/*", PUBLICO),
            new Regla("*", "/auth/**", CUALQUIERA),
            new Regla("*", "/mi/**", CLIENTE),
            new Regla("GET", "/tickets/**", TECNICO),
            new Regla("PUT", "/tickets/*/escalar", TECNICO),
            new Regla("PUT", "/tickets/*/cerrar", TECNICO),
            new Regla("*", "/empleados/**", RRHH),
            new Regla("*", "/clientes/**", GEST_CLIENTES),
            new Regla("GET", "/sitios/**", GEST_CLIENTES),
            new Regla("*", "/usuarios/**", GEST_USUARIOS),
            new Regla("*", "/cobros/**", CONTADOR),
            new Regla("GET", "/reportes/cobros-*", CONTADOR)
    );

    private final AntPathMatcher matcher = new AntPathMatcher();
    private final SesionRepositorio sesiones;

    public SeguridadInterceptor(SesionRepositorio sesiones) {
        this.sesiones = sesiones;
    }

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
        String ruta = req.getRequestURI();
        Set<String> permitidos = REGLAS.stream()
                .filter(r -> (r.metodo().equals("*") || r.metodo().equals(req.getMethod())) && matcher.match(r.patron(), ruta))
                .map(Regla::roles).findFirst().orElse(Set.of(Sesion.ADMIN));
        if (permitidos.contains("PUBLICO")) {
            return true;
        }

        String encabezado = req.getHeader("Authorization");
        String token = encabezado != null && encabezado.startsWith("Bearer ") ? encabezado.substring(7).trim() : null;
        if (token == null || !token.matches("[0-9a-fA-F-]{36}")) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Debe iniciar sesión");
        }
        Sesion sesion = sesiones.buscar(token)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "La sesión expiró. Inicie sesión de nuevo"));
        // El portal /mi es exclusivo de clientes (ni el Administrador entra: no tiene id_cliente).
        boolean autorizado = permitidos == CLIENTE ? sesion.esCliente()
                : permitidos.contains("CUALQUIERA") || sesion.tieneAlguno(permitidos);
        if (!autorizado) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Su rol no tiene permiso para esta opción");
        }
        req.setAttribute(ATRIBUTO, sesion);
        return true;
    }
}
