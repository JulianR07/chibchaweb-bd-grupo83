package co.edu.udistrital.chibchaweb.servicio;

import co.edu.udistrital.chibchaweb.dto.Peticiones.MiPerfilRequest;
import co.edu.udistrital.chibchaweb.error.ApiException;
import co.edu.udistrital.chibchaweb.error.Validar;
import co.edu.udistrital.chibchaweb.modelo.ClientePublico;
import co.edu.udistrital.chibchaweb.modelo.Sesion;
import co.edu.udistrital.chibchaweb.repositorio.ClienteRepositorio;
import co.edu.udistrital.chibchaweb.repositorio.UsuarioRepositorio;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/** RF-05: el cliente actualiza sus propios datos, su tarjeta y su contraseña. */
@Service
public class PerfilServicio {

    private final UsuarioRepositorio usuarios;
    private final ClienteRepositorio clientes;

    public PerfilServicio(UsuarioRepositorio usuarios, ClienteRepositorio clientes) {
        this.usuarios = usuarios;
        this.clientes = clientes;
    }

    /**
     * Actualiza usuario y cliente en una sola transacción. Si se envía una tarjeta nueva se valida
     * y se cifra; si se envía contraseña nueva, primero se verifica la actual.
     */
    @Transactional
    public ClientePublico actualizar(Sesion s, MiPerfilRequest r) {
        usuarios.actualizar(s.idUsuario(), s.correo(), Validar.texto(r.nombres(), "nombres"),
                Validar.texto(r.apellidos(), "apellidos"), Validar.texto(r.telefono(), "telefono"));
        clientes.actualizarDatos(s.idCliente(), Validar.texto(r.paisNacimiento(), "pais_nacimiento"),
                Validar.texto(r.direccion(), "direccion"));

        if (r.numeroTarjeta() != null && !r.numeroTarjeta().isBlank()) {
            String numero = Validar.tarjeta(r.numeroTarjeta(), r.franquiciaTarjeta());
            LocalDate expiracion = Validar.expiracion(r.expiracionTarjeta());
            Validar.codigoSeguridad(r.codigoSeguridad());
            clientes.actualizarTarjeta(s.idCliente(), numero, expiracion, r.franquiciaTarjeta());
        }
        if (r.contrasenaNueva() != null && !r.contrasenaNueva().isBlank()) {
            if (r.contrasenaActual() == null || !usuarios.contrasenaCorrecta(s.idUsuario(), r.contrasenaActual())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "La contraseña actual no es correcta");
            }
            usuarios.cambiarContrasena(s.idUsuario(), AuthServicio.validarContrasena(r.contrasenaNueva()));
        }
        return clientes.buscar(s.idCliente()).orElseThrow();
    }
}
