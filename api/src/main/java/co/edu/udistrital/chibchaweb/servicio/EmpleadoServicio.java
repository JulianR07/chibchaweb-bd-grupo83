package co.edu.udistrital.chibchaweb.servicio;

import co.edu.udistrital.chibchaweb.dto.Peticiones.EmpleadoRequest;
import co.edu.udistrital.chibchaweb.error.ApiException;
import co.edu.udistrital.chibchaweb.error.Validar;
import co.edu.udistrital.chibchaweb.modelo.Empleado;
import co.edu.udistrital.chibchaweb.repositorio.EmpleadoRepositorio;
import co.edu.udistrital.chibchaweb.repositorio.UsuarioRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;

/** R5-9 · RF-16: crear el perfil de un empleado con su cuenta y sus roles. */
@Service
public class EmpleadoServicio {

    private final UsuarioRepositorio usuarios;
    private final EmpleadoRepositorio empleados;

    public EmpleadoServicio(UsuarioRepositorio usuarios, EmpleadoRepositorio empleados) {
        this.usuarios = usuarios;
        this.empleados = empleados;
    }

    /**
     * Inserta en usuario, empleado y empleado_rol (una fila por rol) en una sola
     * transacción. Si un rol no es válido (chk_emp_rol) o la cédula está repetida
     * (uq_emp_cedula), se deshace también el usuario ya insertado.
     */
    @Transactional
    public Empleado registrar(EmpleadoRequest r) {
        String contrasena = AuthServicio.validarContrasena(r.contrasena());
        int edad = Validar.requerido(r.edad(), "edad");
        List<String> roles = r.roles();
        if (roles == null || roles.isEmpty()) {
            throw ApiException.invalido("El empleado debe tener al menos un rol");
        }
        int idUsuario = usuarios.crear(Validar.texto(r.correo(), "correo"), contrasena,
                Validar.texto(r.nombres(), "nombres"), Validar.texto(r.apellidos(), "apellidos"),
                Validar.texto(r.telefono(), "telefono"));
        int idEmpleado = empleados.crear(idUsuario, Validar.texto(r.cedula(), "cedula"), edad);
        for (String rol : new LinkedHashSet<>(roles)) {
            empleados.asignarRol(idEmpleado, rol);
        }
        return empleados.buscar(idEmpleado).orElseThrow();
    }
}
