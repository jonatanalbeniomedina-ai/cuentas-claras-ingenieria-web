package co.cun.gastos.goal;

import co.cun.gastos.common.NotFoundException;
import co.cun.gastos.security.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Metas de ahorro: se crean con un objetivo y se les van sumando aportes hasta completarlas.
 *
 * @author jmedina
 */
@RestController
@RequestMapping("/api/goals")
public class GoalController {

    /** Meta con su avance calculado. */
    public record Goal(long id, String name, BigDecimal targetAmount, BigDecimal savedAmount,
                       LocalDate dueDate, BigDecimal progressPercent, boolean completed) {
    }

    /** Datos para crear una meta. */
    public record GoalRequest(
            @NotBlank(message = "El nombre es obligatorio") @Size(max = 100) String name,
            @NotNull(message = "El objetivo es obligatorio") @DecimalMin(value = "0.01", message = "El objetivo debe ser mayor que cero")
            @Digits(integer = 12, fraction = 2) BigDecimal targetAmount,
            LocalDate dueDate) {
    }

    /** Aporte a una meta. */
    public record ContributionRequest(
            @NotNull(message = "El aporte es obligatorio") @DecimalMin(value = "0.01", message = "El aporte debe ser mayor que cero")
            @Digits(integer = 12, fraction = 2) BigDecimal amount) {
    }

    private static final String SELECT = "SELECT id, name, target_amount, saved_amount, due_date FROM goals";

    private final JdbcClient jdbc;

    /** @author jmedina */
    public GoalController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Lista las metas del usuario. @author jmedina */
    @GetMapping
    public List<Goal> list() {
        return jdbc.sql(SELECT + " WHERE user_id = :u ORDER BY id").param("u", CurrentUser.id())
                .query((rs, i) -> toGoal(rs.getLong("id"), rs.getString("name"), rs.getBigDecimal("target_amount"),
                        rs.getBigDecimal("saved_amount"), rs.getObject("due_date", LocalDate.class)))
                .list();
    }

    /** Crea una meta con ahorro inicial en cero. @author jmedina */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Goal create(@Valid @RequestBody GoalRequest req) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.sql("INSERT INTO goals (user_id, name, target_amount, due_date) VALUES (:u, :n, :t, :d)")
                .param("u", CurrentUser.id()).param("n", req.name().trim()).param("t", req.targetAmount())
                .param("d", req.dueDate()).update(keys, "id");
        return toGoal(keys.getKey().longValue(), req.name().trim(), req.targetAmount(), BigDecimal.ZERO, req.dueDate());
    }

    /** Suma un aporte al ahorro de la meta. @author jmedina */
    @PostMapping("/{id}/contributions")
    public Goal contribute(@PathVariable long id, @Valid @RequestBody ContributionRequest req) {
        long user = CurrentUser.id();
        int rows = jdbc.sql("UPDATE goals SET saved_amount = saved_amount + :a WHERE id = :id AND user_id = :u")
                .param("a", req.amount()).param("id", id).param("u", user).update();
        if (rows == 0) {
            throw new NotFoundException("Meta no encontrada");
        }
        return jdbc.sql(SELECT + " WHERE id = :id AND user_id = :u").param("id", id).param("u", user)
                .query((rs, i) -> toGoal(rs.getLong("id"), rs.getString("name"), rs.getBigDecimal("target_amount"),
                        rs.getBigDecimal("saved_amount"), rs.getObject("due_date", LocalDate.class)))
                .single();
    }

    /** Borra una meta. @author jmedina */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        int rows = jdbc.sql("DELETE FROM goals WHERE id = :id AND user_id = :u")
                .param("id", id).param("u", CurrentUser.id()).update();
        if (rows == 0) {
            throw new NotFoundException("Meta no encontrada");
        }
    }

    private Goal toGoal(long id, String name, BigDecimal target, BigDecimal saved, LocalDate due) {
        BigDecimal progress = saved.multiply(BigDecimal.valueOf(100)).divide(target, 1, RoundingMode.HALF_UP);
        return new Goal(id, name, target, saved, due, progress, saved.compareTo(target) >= 0);
    }
}
