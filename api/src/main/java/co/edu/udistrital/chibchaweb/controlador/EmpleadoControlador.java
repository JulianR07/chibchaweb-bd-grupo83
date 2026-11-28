package co.edu.udistrital.chibchaweb.controlador;

import co.edu.udistrital.chibchaweb.dto.Peticiones.EmpleadoRequest;
import co.edu.udistrital.chibchaweb.error.ApiException;
import co.edu.udistrital.chibchaweb.modelo.Empleado;
import co.edu.udistrital.chibchaweb.repositorio.EmpleadoRepositorio;
import co.edu.udistrital.chibchaweb.servicio.EmpleadoServicio;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** RF-16 y RF-17: registrar y consultar empleados. */
@RestController
@RequestMapping("/empleados")
public class EmpleadoControlador {

    private final EmpleadoRepositorio repo;
    private final EmpleadoServicio servicio;

    public EmpleadoControlador(EmpleadoRepositorio repo, EmpleadoServicio servicio) {
        this.repo = repo;
        this.servicio = servicio;
    }

    @GetMapping
    public List<Empleado> listar() {
        return repo.listar();
    }

    @GetMapping("/{id}")
    public Empleado obtener(@PathVariable int id) {
        return repo.buscar(id).orElseThrow(() -> ApiException.noEncontrado("Empleado", id));
    }

    /** R5-9: crea usuario + empleado + roles en una transacción. */
    @PostMapping
    public ResponseEntity<Empleado> registrar(@RequestBody EmpleadoRequest r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.registrar(r));
    }
}
