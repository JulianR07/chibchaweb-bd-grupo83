package co.edu.udistrital.chibchaweb.repositorio;

import co.edu.udistrital.chibchaweb.modelo.PlanHosting;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Acceso a la tabla plan_hosting con JdbcTemplate. */
@Repository
public class PlanRepositorio {

    private static final RowMapper<PlanHosting> MAPPER = (rs, i) -> new PlanHosting(
            rs.getInt("num_plan"), rs.getString("nombre"), rs.getString("descripcion"), rs.getBigDecimal("precio"));

    private final JdbcTemplate jdbc;

    public PlanRepositorio(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<PlanHosting> listar() {
        return jdbc.query("SELECT num_plan, nombre, descripcion, precio FROM plan_hosting ORDER BY num_plan", MAPPER);
    }

    public Optional<PlanHosting> buscar(int numPlan) {
        return jdbc.query("SELECT num_plan, nombre, descripcion, precio FROM plan_hosting WHERE num_plan = ?",
                MAPPER, numPlan).stream().findFirst();
    }

    public void crear(int numPlan, String nombre, String descripcion, BigDecimal precio) {
        jdbc.update("INSERT INTO plan_hosting (num_plan, nombre, descripcion, precio) VALUES (?, ?, ?, ?)",
                numPlan, nombre, descripcion, precio);
    }

    public int actualizar(int numPlan, String nombre, String descripcion, BigDecimal precio) {
        return jdbc.update("UPDATE plan_hosting SET nombre = ?, descripcion = ?, precio = ? WHERE num_plan = ?",
                nombre, descripcion, precio, numPlan);
    }

    public int eliminar(int numPlan) {
        return jdbc.update("DELETE FROM plan_hosting WHERE num_plan = ?", numPlan);
    }

    /** Valor del periodo = precio mensual x meses del plan de pago (función fn_monto_hosting). */
    public BigDecimal montoHosting(int numPlan, String planPago) {
        return jdbc.queryForObject("SELECT fn_monto_hosting(?, ?)", BigDecimal.class, numPlan, planPago);
    }
}
