package co.edu.udistrital.chibchaweb.controlador;

import co.edu.udistrital.chibchaweb.dto.Peticiones.PlanRequest;
import co.edu.udistrital.chibchaweb.error.ApiException;
import co.edu.udistrital.chibchaweb.error.Validar;
import co.edu.udistrital.chibchaweb.modelo.PlanHosting;
import co.edu.udistrital.chibchaweb.repositorio.PlanRepositorio;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** CRUD de planes de hosting (R2). */
@RestController
@RequestMapping("/planes")
public class PlanControlador {

    private final PlanRepositorio repo;

    public PlanControlador(PlanRepositorio repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<PlanHosting> listar() {
        return repo.listar();
    }

    @GetMapping("/{id}")
    public PlanHosting obtener(@PathVariable int id) {
        return repo.buscar(id).orElseThrow(() -> ApiException.noEncontrado("Plan de hosting", id));
    }

    @PostMapping
    public ResponseEntity<PlanHosting> crear(@RequestBody PlanRequest r) {
        int id = Validar.requerido(r.numPlan(), "num_plan");
        repo.crear(id, Validar.texto(r.nombre(), "nombre"), r.descripcion(), Validar.requerido(r.precio(), "precio"));
        return ResponseEntity.status(HttpStatus.CREATED).body(repo.buscar(id).orElseThrow());
    }

    @PutMapping("/{id}")
    public PlanHosting actualizar(@PathVariable int id, @RequestBody PlanRequest r) {
        int filas = repo.actualizar(id, Validar.texto(r.nombre(), "nombre"), r.descripcion(),
                Validar.requerido(r.precio(), "precio"));
        if (filas == 0) throw ApiException.noEncontrado("Plan de hosting", id);
        return repo.buscar(id).orElseThrow();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable int id) {
        if (repo.eliminar(id) == 0) throw ApiException.noEncontrado("Plan de hosting", id);
        return ResponseEntity.noContent().build();
    }
}
