package co.cun.gastos.budget;

import co.cun.gastos.budget.BudgetService.BudgetStatus;
import co.cun.gastos.category.CategoryRepository;
import co.cun.gastos.common.BusinessException;
import co.cun.gastos.common.NotFoundException;
import co.cun.gastos.security.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Presupuestos mensuales por categoría de gasto, con la alerta cuando el gasto se acerca o supera el límite.
 *
 * @author jmedina
 */
@RestController
@RequestMapping("/api/budgets")
public class BudgetController {

    /** Datos para fijar el límite de una categoría en un mes (formato aaaa-mm). */
    public record BudgetRequest(
            @NotNull(message = "La categoría es obligatoria") Long categoryId,
            @NotNull @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])", message = "El mes debe tener el formato aaaa-mm") String month,
            @NotNull(message = "El límite es obligatorio")
            @DecimalMin(value = "0.01", message = "El límite debe ser mayor que cero")
            @Digits(integer = 12, fraction = 2) BigDecimal limitAmount) {
    }

    private final JdbcClient jdbc;
    private final BudgetService service;
    private final CategoryRepository categories;

    /** @author jmedina */
    public BudgetController(JdbcClient jdbc, BudgetService service, CategoryRepository categories) {
        this.jdbc = jdbc;
        this.service = service;
        this.categories = categories;
    }

    /** Presupuestos del mes (por defecto el actual) con lo gastado y su nivel de alerta. @author jmedina */
    @GetMapping
    public List<BudgetStatus> list(@RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth month) {
        return service.statusOf(CurrentUser.id(), month == null ? YearMonth.now() : month);
    }

    /** Crea el presupuesto; solo las categorías de gasto lo admiten y no puede repetirse en el mes. @author jmedina */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BudgetStatus create(@Valid @RequestBody BudgetRequest req) {
        long user = CurrentUser.id();
        String type = categories.typeOf(user, req.categoryId())
                .orElseThrow(() -> new NotFoundException("Categoría no encontrada"));
        if (!"EXPENSE".equals(type)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Solo las categorías de gasto pueden tener presupuesto");
        }
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.sql("INSERT INTO budgets (user_id, category_id, period, limit_amount) VALUES (:u, :c, :m, :l)")
                .param("u", user).param("c", req.categoryId()).param("m", req.month()).param("l", req.limitAmount())
                .update(keys, "id");
        long id = keys.getKey().longValue();
        return service.statusOf(user, YearMonth.parse(req.month())).stream()
                .filter(b -> b.id() == id).findFirst().orElseThrow();
    }

    /** Borra un presupuesto. @author jmedina */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        int rows = jdbc.sql("DELETE FROM budgets WHERE id = :id AND user_id = :u")
                .param("id", id).param("u", CurrentUser.id()).update();
        if (rows == 0) {
            throw new NotFoundException("Presupuesto no encontrado");
        }
    }
}
