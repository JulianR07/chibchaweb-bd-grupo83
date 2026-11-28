package co.edu.udistrital.chibchaweb.controlador;

import co.edu.udistrital.chibchaweb.dto.Peticiones.UsuarioRequest;
import co.edu.udistrital.chibchaweb.error.ApiException;
import co.edu.udistrital.chibchaweb.error.Validar;
import co.edu.udistrital.chibchaweb.modelo.Usuario;
import co.edu.udistrital.chibchaweb.repositorio.UsuarioRepositorio;
import co.edu.udistrital.chibchaweb.servicio.AuthServicio;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** CRUD de cuentas de usuario (R2) + desbloqueo de cuenta. */
@RestController
@RequestMapping("/usuarios")
public class UsuarioControlador {

    private final UsuarioRepositorio repo;

    public UsuarioControlador(UsuarioRepositorio repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<Usuario> listar() {
        return repo.listar();
    }

    @GetMapping("/{id}")
    public Usuario obtener(@PathVariable int id) {
        return repo.buscar(id).orElseThrow(() -> ApiException.noEncontrado("Usuario", id));
    }

    @PostMapping
    public ResponseEntity<Usuario> crear(@RequestBody UsuarioRequest r) {
        int id = repo.crear(Validar.texto(r.correo(), "correo"), AuthServicio.validarContrasena(r.contrasena()),
                Validar.texto(r.nombres(), "nombres"), Validar.texto(r.apellidos(), "apellidos"),
                Validar.texto(r.telefono(), "telefono"));
        return ResponseEntity.status(HttpStatus.CREATED).body(repo.buscar(id).orElseThrow());
    }

    /** Actualiza datos personales; si viene "contrasena" también la cambia (misma transacción). */
    @PutMapping("/{id}")
    @Transactional
    public Usuario actualizar(@PathVariable int id, @RequestBody UsuarioRequest r) {
        int filas = repo.actualizar(id, Validar.texto(r.correo(), "correo"), Validar.texto(r.nombres(), "nombres"),
                Validar.texto(r.apellidos(), "apellidos"), Validar.texto(r.telefono(), "telefono"));
        if (filas == 0) throw ApiException.noEncontrado("Usuario", id);
        if (r.contrasena() != null && !r.contrasena().isBlank()) {
            repo.cambiarContrasena(id, AuthServicio.validarContrasena(r.contrasena()));
        }
        return repo.buscar(id).orElseThrow();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable int id) {
        if (repo.eliminar(id) == 0) throw ApiException.noEncontrado("Usuario", id);
        return ResponseEntity.noContent().build();
    }

    /** Reinicia los intentos fallidos y desbloquea la cuenta (Gestionador de Usuarios). */
    @PutMapping("/{id}/desbloquear")
    public Usuario desbloquear(@PathVariable int id) {
        repo.buscar(id).orElseThrow(() -> ApiException.noEncontrado("Usuario", id));
        repo.reiniciarIntentos(id);
        return repo.buscar(id).orElseThrow();
    }
}
