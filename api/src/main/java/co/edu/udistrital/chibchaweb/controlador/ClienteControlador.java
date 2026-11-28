package co.edu.udistrital.chibchaweb.controlador;

import co.edu.udistrital.chibchaweb.dto.Peticiones.ClienteRequest;
import co.edu.udistrital.chibchaweb.error.ApiException;
import co.edu.udistrital.chibchaweb.error.Validar;
import co.edu.udistrital.chibchaweb.modelo.ClientePublico;
import co.edu.udistrital.chibchaweb.repositorio.ClienteRepositorio;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * CRUD de clientes (R2). Las lecturas usan la vista de seguridad v_clientes_publico (R4),
 * por lo que la tarjeta nunca sale de la base de datos.
 */
@RestController
@RequestMapping("/clientes")
public class ClienteControlador {

    private final ClienteRepositorio repo;

    public ClienteControlador(ClienteRepositorio repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<ClientePublico> listar() {
        return repo.listar();
    }

    @GetMapping("/{id}")
    public ClientePublico obtener(@PathVariable int id) {
        return repo.buscar(id).orElseThrow(() -> ApiException.noEncontrado("Cliente", id));
    }

    /** Sitios del cliente leídos desde la vista v_sitios_cliente (R4). */
    @GetMapping("/{id}/sitios")
    public List<Map<String, Object>> sitios(@PathVariable int id) {
        repo.buscar(id).orElseThrow(() -> ApiException.noEncontrado("Cliente", id));
        return repo.sitiosDelCliente(id);
    }

    /** Crea el perfil de cliente para un usuario ya existente. */
    @PostMapping
    public ResponseEntity<ClientePublico> crear(@RequestBody ClienteRequest r) {
        String numero = Validar.tarjeta(r.numeroTarjeta(), r.franquiciaTarjeta());
        LocalDate expiracion = Validar.expiracion(r.expiracionTarjeta());
        Validar.codigoSeguridad(r.codigoSeguridad());
        int id = repo.crear(Validar.requerido(r.idUsuario(), "id_usuario"),
                Validar.texto(r.paisNacimiento(), "pais_nacimiento"), Validar.texto(r.direccion(), "direccion"),
                numero, expiracion, r.franquiciaTarjeta());
        return ResponseEntity.status(HttpStatus.CREATED).body(repo.buscar(id).orElseThrow());
    }

    /** RF-05: actualiza país y dirección; si se envía numero_tarjeta, también reemplaza la tarjeta. */
    @PutMapping("/{id}")
    @Transactional
    public ClientePublico actualizar(@PathVariable int id, @RequestBody ClienteRequest r) {
        int filas = repo.actualizarDatos(id, Validar.texto(r.paisNacimiento(), "pais_nacimiento"),
                Validar.texto(r.direccion(), "direccion"));
        if (filas == 0) throw ApiException.noEncontrado("Cliente", id);
        if (r.numeroTarjeta() != null && !r.numeroTarjeta().isBlank()) {
            String numero = Validar.tarjeta(r.numeroTarjeta(), r.franquiciaTarjeta());
            LocalDate expiracion = Validar.expiracion(r.expiracionTarjeta());
            Validar.codigoSeguridad(r.codigoSeguridad());
            repo.actualizarTarjeta(id, numero, expiracion, r.franquiciaTarjeta());
        }
        return repo.buscar(id).orElseThrow();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable int id) {
        if (repo.eliminar(id) == 0) throw ApiException.noEncontrado("Cliente", id);
        return ResponseEntity.noContent().build();
    }
}
