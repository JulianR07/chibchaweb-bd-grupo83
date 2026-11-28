package co.edu.udistrital.chibchaweb.repositorio;

import co.edu.udistrital.chibchaweb.modelo.ClientePublico;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Acceso a cliente. Las lecturas se hacen sobre la VISTA v_clientes_publico,
 * que no expone la tarjeta. Las escrituras cifran la tarjeta con pgp_sym_encrypt.
 */
@Repository
public class ClienteRepositorio {

    private static final RowMapper<ClientePublico> MAPPER = (rs, i) -> new ClientePublico(
            rs.getInt("id_cliente"), rs.getInt("id_usuario"), rs.getString("nombres"), rs.getString("apellidos"),
            rs.getString("correo"), rs.getString("telefono"), rs.getString("pais_nacimiento"),
            rs.getString("direccion"), rs.getString("franquicia_tarjeta"), rs.getString("tarjeta"),
            rs.getObject("tarjeta_expiracion", LocalDate.class));

    private final JdbcTemplate jdbc;
    private final String claveCifrado;

    public ClienteRepositorio(JdbcTemplate jdbc, @Value("${chibchaweb.clave-cifrado}") String claveCifrado) {
        this.jdbc = jdbc;
        this.claveCifrado = claveCifrado;
    }

    public List<ClientePublico> listar() {
        return jdbc.query("SELECT * FROM v_clientes_publico ORDER BY id_cliente", MAPPER);
    }

    public Optional<ClientePublico> buscar(int id) {
        return jdbc.query("SELECT * FROM v_clientes_publico WHERE id_cliente = ?", MAPPER, id).stream().findFirst();
    }

    public int crear(int idUsuario, String pais, String direccion, String numeroTarjeta,
                     LocalDate expiracion, String franquicia) {
        return jdbc.queryForObject(
                "INSERT INTO cliente (id_usuario, pais_nacimiento, direccion, tarjeta_credito, tarjeta_ultimos4, "
                        + "tarjeta_expiracion, franquicia_tarjeta) "
                        + "VALUES (?, ?, ?, encode(pgp_sym_encrypt(?, ?), 'base64'), right(?, 4), ?, upper(?)) "
                        + "RETURNING id_cliente",
                Integer.class, idUsuario, pais, direccion, numeroTarjeta, claveCifrado, numeroTarjeta,
                expiracion, franquicia);
    }

    public int actualizarDatos(int id, String pais, String direccion) {
        return jdbc.update("UPDATE cliente SET pais_nacimiento = ?, direccion = ? WHERE id_cliente = ?",
                pais, direccion, id);
    }

    public int actualizarTarjeta(int id, String numeroTarjeta, LocalDate expiracion, String franquicia) {
        return jdbc.update("UPDATE cliente SET tarjeta_credito = encode(pgp_sym_encrypt(?, ?), 'base64'), "
                        + "tarjeta_ultimos4 = right(?, 4), tarjeta_expiracion = ?, franquicia_tarjeta = upper(?) "
                        + "WHERE id_cliente = ?",
                numeroTarjeta, claveCifrado, numeroTarjeta, expiracion, franquicia, id);
    }

    public int eliminar(int id) {
        return jdbc.update("DELETE FROM cliente WHERE id_cliente = ?", id);
    }

    /** Fecha de vencimiento de la tarjeta del cliente (vacío si el cliente no existe). */
    public Optional<LocalDate> expiracionTarjeta(int id) {
        return jdbc.query("SELECT tarjeta_expiracion FROM cliente WHERE id_cliente = ?",
                (rs, i) -> rs.getObject(1, LocalDate.class), id).stream().findFirst();
    }

    /** Datos de contacto para el XML que se envía al registrador. */
    public Map<String, Object> datosContacto(int id) {
        return jdbc.queryForMap("SELECT u.nombres || ' ' || u.apellidos AS nombre, u.correo, u.telefono, "
                + "c.direccion, c.pais_nacimiento FROM cliente c JOIN usuario u ON u.id_usuario = c.id_usuario "
                + "WHERE c.id_cliente = ?", id);
    }

    /** Sitios del cliente usando la vista v_sitios_cliente. */
    public List<Map<String, Object>> sitiosDelCliente(int id) {
        return jdbc.queryForList("SELECT * FROM v_sitios_cliente WHERE id_cliente = ? ORDER BY id_sitio", id);
    }
}
