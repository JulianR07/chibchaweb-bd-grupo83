package co.edu.udistrital.chibchaweb.controlador;

import co.edu.udistrital.chibchaweb.dto.Peticiones.RegistradorRequest;
import co.edu.udistrital.chibchaweb.error.ApiException;
import co.edu.udistrital.chibchaweb.error.Validar;
import co.edu.udistrital.chibchaweb.modelo.Registrador;
import co.edu.udistrital.chibchaweb.repositorio.RegistradorRepositorio;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** CRUD de registradores de dominio (R2). */
@RestController
@RequestMapping("/registradores")
public class RegistradorControlador {

    private final RegistradorRepositorio repo;

    public RegistradorControlador(RegistradorRepositorio repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<Registrador> listar() {
        return repo.listar();
    }

    @GetMapping("/{id}")
    public Registrador obtener(@PathVariable int id) {
        return repo.buscar(id).orElseThrow(() -> ApiException.noEncontrado("Registrador", id));
    }

    @PostMapping
    public ResponseEntity<Registrador> crear(@RequestBody RegistradorRequest r) {
        int id = repo.crear(Validar.texto(r.nombre(), "nombre"), Validar.texto(r.urlApi(), "url_api"),
                r.activo() == null || r.activo());
        return ResponseEntity.status(HttpStatus.CREATED).body(repo.buscar(id).orElseThrow());
    }

    @PutMapping("/{id}")
    public Registrador actualizar(@PathVariable int id, @RequestBody RegistradorRequest r) {
        int filas = repo.actualizar(id, Validar.texto(r.nombre(), "nombre"), Validar.texto(r.urlApi(), "url_api"),
                r.activo() == null || r.activo());
        if (filas == 0) throw ApiException.noEncontrado("Registrador", id);
        return repo.buscar(id).orElseThrow();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable int id) {
        if (repo.eliminar(id) == 0) throw ApiException.noEncontrado("Registrador", id);
        return ResponseEntity.noContent().build();
    }
}
