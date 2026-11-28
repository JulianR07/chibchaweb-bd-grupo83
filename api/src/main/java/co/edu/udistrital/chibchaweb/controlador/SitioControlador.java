package co.edu.udistrital.chibchaweb.controlador;

import co.edu.udistrital.chibchaweb.dto.Peticiones.SitioRequest;
import co.edu.udistrital.chibchaweb.error.ApiException;
import co.edu.udistrital.chibchaweb.error.Validar;
import co.edu.udistrital.chibchaweb.modelo.SitioWeb;
import co.edu.udistrital.chibchaweb.repositorio.SitioRepositorio;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * CRUD de sitios web (R2). El alta "real" de un cliente se hace con
 * POST /hosting/contratar, que además crea la solicitud y el cobro.
 */
@RestController
@RequestMapping("/sitios")
public class SitioControlador {

    private final SitioRepositorio repo;

    public SitioControlador(SitioRepositorio repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<SitioWeb> listar() {
        return repo.listar();
    }

    /** R4: lista los sitios desde la vista v_sitios_cliente (sitio + plan + propietario). */
    @GetMapping("/detalle")
    public List<Map<String, Object>> detalle() {
        return repo.detalle();
    }

    @GetMapping("/{id}")
    public SitioWeb obtener(@PathVariable int id) {
        return repo.buscar(id).orElseThrow(() -> ApiException.noEncontrado("Sitio web", id));
    }

    @PostMapping
    public ResponseEntity<SitioWeb> crear(@RequestBody SitioRequest r) {
        int id = repo.crear(Validar.requerido(r.idCliente(), "id_cliente"), Validar.texto(r.url(), "url"),
                Validar.texto(r.plataforma(), "plataforma"), Validar.texto(r.planPago(), "plan_pago"),
                Validar.requerido(r.numPlan(), "num_plan"), null);
        return ResponseEntity.status(HttpStatus.CREATED).body(repo.buscar(id).orElseThrow());
    }

    @PutMapping("/{id}")
    public SitioWeb actualizar(@PathVariable int id, @RequestBody SitioRequest r) {
        int filas = repo.actualizar(id, Validar.requerido(r.idCliente(), "id_cliente"), Validar.texto(r.url(), "url"),
                Validar.texto(r.plataforma(), "plataforma"), Validar.texto(r.planPago(), "plan_pago"),
                Validar.requerido(r.numPlan(), "num_plan"));
        if (filas == 0) throw ApiException.noEncontrado("Sitio web", id);
        return repo.buscar(id).orElseThrow();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable int id) {
        if (repo.eliminar(id) == 0) throw ApiException.noEncontrado("Sitio web", id);
        return ResponseEntity.noContent().build();
    }
}
