package co.edu.udistrital.chibchaweb.servicio;

import co.edu.udistrital.chibchaweb.dto.Peticiones.LoginRequest;
import co.edu.udistrital.chibchaweb.dto.Peticiones.RegistroClienteRequest;
import co.edu.udistrital.chibchaweb.error.ApiException;
import co.edu.udistrital.chibchaweb.error.Validar;
import co.edu.udistrital.chibchaweb.modelo.Usuario;
import co.edu.udistrital.chibchaweb.modelo.Sesion;
import co.edu.udistrital.chibchaweb.repositorio.ClienteRepositorio;
import co.edu.udistrital.chibchaweb.repositorio.SesionRepositorio;
import co.edu.udistrital.chibchaweb.repositorio.UsuarioRepositorio;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/** R5-1 Registro de cliente y R5-2 Inicio de sesión con bloqueo. */
@Service
public class AuthServicio {

    private final UsuarioRepositorio usuarios;
    private final ClienteRepositorio clientes;
    private final SesionRepositorio sesiones;

    public AuthServicio(UsuarioRepositorio usuarios, ClienteRepositorio clientes, SesionRepositorio sesiones) {
        this.usuarios = usuarios;
        this.clientes = clientes;
        this.sesiones = sesiones;
    }

    /** Valida la contraseña en claro (el CHECK de la BD se aplica al hash). */
    public static String validarContrasena(String contrasena) {
        String c = Validar.texto(contrasena, "contrasena");
        if (c.length() < 8) {
            throw ApiException.invalido("La contraseña debe tener al menos 8 caracteres");
        }
        return c;
    }

    /**
     * R5-1 · RF-01: registra un cliente nuevo.
     * Una sola transacción inserta en usuario (contraseña con hash bcrypt) y en cliente
     * (tarjeta cifrada). Si el segundo INSERT falla, el primero se deshace (ROLLBACK).
     */
    @Transactional
    public Map<String, Object> registrarCliente(RegistroClienteRequest r) {
        String contrasena = validarContrasena(r.contrasena());
        String numero = Validar.tarjeta(r.numeroTarjeta(), r.franquiciaTarjeta());
        LocalDate expiracion = Validar.expiracion(r.expiracionTarjeta());
        Validar.codigoSeguridad(r.codigoSeguridad());

        int idUsuario = usuarios.crear(Validar.texto(r.correo(), "correo"), contrasena,
                Validar.texto(r.nombres(), "nombres"), Validar.texto(r.apellidos(), "apellidos"),
                Validar.texto(r.telefono(), "telefono"));
        int idCliente = clientes.crear(idUsuario, Validar.texto(r.paisNacimiento(), "pais_nacimiento"),
                Validar.texto(r.direccion(), "direccion"), numero, expiracion, r.franquiciaTarjeta());

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("mensaje", "Cliente registrado correctamente");
        res.put("id_usuario", idUsuario);
        res.put("id_cliente", idCliente);
        return res;
    }

    /**
     * R5-2 · RF-02 / RNF-02: inicio de sesión.
     * - Si la cuenta está bloqueada responde 423 aunque la contraseña sea correcta.
     * - Cada fallo suma un intento; al tercero la cuenta queda bloqueada.
     * - Un acceso correcto reinicia el contador y crea una fila en sesion (token de 8 horas).
     * noRollbackFor: el intento fallido debe QUEDAR guardado aunque se responda con error.
     */
    @Transactional(noRollbackFor = ApiException.class)
    public Map<String, Object> login(LoginRequest r) {
        String correo = Validar.texto(r.correo(), "correo");
        String contrasena = Validar.texto(r.contrasena(), "contrasena");
        Usuario u = usuarios.buscarPorCorreo(correo)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos"));

        if (Boolean.TRUE.equals(u.bloqueado())) {
            throw new ApiException(HttpStatus.LOCKED,
                    "La cuenta está bloqueada por 3 intentos fallidos. Contacte al Gestionador de Usuarios");
        }
        if (!usuarios.contrasenaCorrecta(u.idUsuario(), contrasena)) {
            int intentos = usuarios.registrarIntentoFallido(u.idUsuario());
            if (intentos >= 3) {
                throw new ApiException(HttpStatus.LOCKED, "Contraseña incorrecta. La cuenta quedó bloqueada");
            }
            throw new ApiException(HttpStatus.UNAUTHORIZED,
                    "Correo o contraseña incorrectos. Intentos restantes: " + (3 - intentos));
        }
        usuarios.reiniciarIntentos(u.idUsuario());

        String token = sesiones.crear(u.idUsuario());
        Sesion s = sesiones.buscar(token).orElseThrow();
        if (s.roles().isEmpty()) {
            sesiones.eliminar(token);
            throw new ApiException(HttpStatus.FORBIDDEN, "Su cuenta no tiene un perfil de cliente ni roles asignados");
        }
        Map<String, Object> res = new LinkedHashMap<>(datosSesion(s));
        res.put("mensaje", "Bienvenido(a), " + u.nombres());
        return res;
    }

    /** Datos de la sesión que se envían a la página (sin información sensible). */
    public static Map<String, Object> datosSesion(Sesion s) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("token", s.token());
        res.put("id_usuario", s.idUsuario());
        res.put("nombre", s.nombre());
        res.put("correo", s.correo());
        res.put("tipo", s.esCliente() ? "CLIENTE" : "EMPLEADO");
        res.put("id_cliente", s.idCliente());
        res.put("id_empleado", s.idEmpleado());
        res.put("roles", s.roles());
        return res;
    }

    /** Cierra la sesión: borra el token de la tabla sesion. */
    @Transactional
    public void logout(Sesion s) {
        sesiones.eliminar(s.token());
    }
}
