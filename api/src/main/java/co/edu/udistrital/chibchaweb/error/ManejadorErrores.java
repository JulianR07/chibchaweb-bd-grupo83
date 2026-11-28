package co.edu.udistrital.chibchaweb.error;

import jakarta.servlet.http.HttpServletRequest;
import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Convierte cualquier error en una respuesta JSON uniforme:
 * { "status": 409, "error": "Conflict", "mensaje": "...", "ruta": "/clientes/1" }
 * Los errores de PostgreSQL se traducen por SQLSTATE y por nombre de restricción.
 */
@RestControllerAdvice
public class ManejadorErrores {

    /** Mensajes legibles para cada restricción con nombre del DDL. */
    private static final Map<String, String> MENSAJES = Map.ofEntries(
            Map.entry("uq_usr_correo", "Ya existe un usuario con ese correo electrónico (RN-02)"),
            Map.entry("chk_usr_correo", "El correo electrónico no tiene un formato válido"),
            Map.entry("chk_usr_pass", "La contraseña debe tener al menos 8 caracteres"),
            Map.entry("uq_emp_cedula", "Ya existe un empleado con esa cédula (RN-17)"),
            Map.entry("uq_emp_usuario", "Ese usuario ya tiene un perfil de empleado"),
            Map.entry("uq_cli_usuario", "Ese usuario ya tiene un perfil de cliente"),
            Map.entry("chk_emp_edad", "El empleado debe tener entre 18 y 100 años"),
            Map.entry("chk_emp_rol", "Rol no válido para un empleado (RN-03)"),
            Map.entry("pk_empleado_rol", "El empleado ya tiene ese rol asignado"),
            Map.entry("chk_cli_franquicia", "La franquicia debe ser VISA, MASTERCARD o DINERS (RN-08)"),
            Map.entry("pk_plan_hosting", "Ya existe un plan con ese número"),
            Map.entry("uq_plan_nombre", "Ya existe un plan con ese nombre"),
            Map.entry("chk_plan_nombre", "El plan debe ser Chibcha-Platino, Chibcha-Plata o Chibcha-Oro (RN-06)"),
            Map.entry("chk_plan_precio", "El precio del plan debe ser mayor que 0"),
            Map.entry("uq_reg_nombre", "Ya existe un registrador con ese nombre"),
            Map.entry("chk_reg_url", "La URL del registrador debe empezar por http:// o https://"),
            Map.entry("uq_sitio_url", "Ya existe un sitio web con esa URL (RN-05)"),
            Map.entry("chk_sitio_plat", "La plataforma debe ser Windows o Unix"),
            Map.entry("chk_sitio_pago", "El plan de pago debe ser mensual, trimestral, semestral o anual (RN-07)"),
            Map.entry("uq_sol_dominio_activo", "Ese dominio ya tiene una solicitud pendiente (RN-13)"),
            Map.entry("chk_sol_dominio_formato", "El nombre de dominio no es válido (ej.: midominio.com)"),
            Map.entry("chk_ticket_nivel", "El nivel de servicio debe ser 1, 2 o 3 (RN-16)"),
            Map.entry("chk_ticket_estado", "El estado del ticket debe ser Abierto, En progreso o Cerrado"),
            Map.entry("chk_cobro_estado", "El estado del cobro debe ser PENDIENTE, PAGADO o RECHAZADO")
    );

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, Object>> negocio(ApiException ex, HttpServletRequest req) {
        return responder(ex.getStatus(), ex.getMessage(), req);
    }

    @ExceptionHandler(EmptyResultDataAccessException.class)
    public ResponseEntity<Map<String, Object>> vacio(EmptyResultDataAccessException ex, HttpServletRequest req) {
        return responder(HttpStatus.NOT_FOUND, "El recurso solicitado no existe", req);
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<Map<String, Object>> baseDeDatos(DataAccessException ex, HttpServletRequest req) {
        Throwable causa = ex.getMostSpecificCause();
        if (!(causa instanceof PSQLException psql) || psql.getServerErrorMessage() == null) {
            return responder(HttpStatus.INTERNAL_SERVER_ERROR, "Error de base de datos: " + causa.getMessage(), req);
        }
        ServerErrorMessage sem = psql.getServerErrorMessage();
        String sqlState = psql.getSQLState();
        String restriccion = sem.getConstraint();
        String conocido = restriccion == null ? null : MENSAJES.get(restriccion);

        switch (sqlState) {
            case "23505": // unique_violation
                return responder(HttpStatus.CONFLICT,
                        conocido != null ? conocido : "Valor duplicado (" + restriccion + ")", req);
            case "23503": // foreign_key_violation
                if ("DELETE".equals(req.getMethod())) {
                    return responder(HttpStatus.CONFLICT, "No se puede eliminar: el registro tiene datos asociados en la tabla "
                            + sem.getTable() + " (" + restriccion + ", ON DELETE RESTRICT)", req);
                }
                return responder(HttpStatus.CONFLICT,
                        "El registro referenciado no existe (" + restriccion + ")", req);
            case "23514": // check_violation
                return responder(HttpStatus.BAD_REQUEST,
                        conocido != null ? conocido : "Valor no permitido (" + restriccion + ")", req);
            case "23502": // not_null_violation
                return responder(HttpStatus.BAD_REQUEST, "El campo '" + sem.getColumn() + "' es obligatorio", req);
            case "22P02", "22007", "22008", "22003", "22001": // formato, fecha, rango, longitud
                return responder(HttpStatus.BAD_REQUEST, "Dato con formato inválido: " + sem.getMessage(), req);
            case "P0001": // RAISE EXCEPTION de un trigger
                return responder(HttpStatus.CONFLICT, sem.getMessage(), req);
            case "42501": // insufficient_privilege
                return responder(HttpStatus.FORBIDDEN, "Permiso denegado en la base de datos: " + sem.getMessage(), req);
            default:
                return responder(HttpStatus.INTERNAL_SERVER_ERROR, "Error de base de datos: " + sem.getMessage(), req);
        }
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> jsonInvalido(HttpMessageNotReadableException ex, HttpServletRequest req) {
        return responder(HttpStatus.BAD_REQUEST, "El cuerpo de la petición no es un JSON válido", req);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> tipoInvalido(MethodArgumentTypeMismatchException ex, HttpServletRequest req) {
        return responder(HttpStatus.BAD_REQUEST, "El parámetro '" + ex.getName() + "' tiene un valor inválido", req);
    }

    /** Cualquier otro error inesperado: 500 con el mensaje, para no devolver una página HTML. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> inesperado(Exception ex, HttpServletRequest req) {
        // Errores propios de Spring MVC (404 de recurso, 405 método no permitido...) conservan su código
        if (ex instanceof ErrorResponse er) {
            HttpStatus st = HttpStatus.resolve(er.getStatusCode().value());
            return responder(st != null ? st : HttpStatus.BAD_REQUEST, ex.getMessage(), req);
        }
        return responder(HttpStatus.INTERNAL_SERVER_ERROR, "Error inesperado: " + ex.getMessage(), req);
    }

    private ResponseEntity<Map<String, Object>> responder(HttpStatus status, String mensaje, HttpServletRequest req) {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("status", status.value());
        cuerpo.put("error", status.getReasonPhrase());
        cuerpo.put("mensaje", mensaje);
        cuerpo.put("ruta", req.getRequestURI());
        cuerpo.put("fecha", LocalDateTime.now().toString());
        return ResponseEntity.status(status).body(cuerpo);
    }
}
