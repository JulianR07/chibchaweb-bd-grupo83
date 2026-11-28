package co.edu.udistrital.chibchaweb.error;

import org.springframework.http.HttpStatus;

/**
 * Error de negocio con su código HTTP. Lanzarla dentro de un método @Transactional
 * provoca ROLLBACK de todo lo hecho en la transacción (es RuntimeException).
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String mensaje) {
        super(mensaje);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public static ApiException noEncontrado(String entidad, Object id) {
        return new ApiException(HttpStatus.NOT_FOUND, entidad + " con id " + id + " no existe");
    }

    public static ApiException invalido(String mensaje) {
        return new ApiException(HttpStatus.BAD_REQUEST, mensaje);
    }

    public static ApiException conflicto(String mensaje) {
        return new ApiException(HttpStatus.CONFLICT, mensaje);
    }
}
