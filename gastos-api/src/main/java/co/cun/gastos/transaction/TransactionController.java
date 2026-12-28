package co.cun.gastos.transaction;

import co.cun.gastos.category.CategoryRepository;
import co.cun.gastos.common.NotFoundException;
import co.cun.gastos.security.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Movimientos (gastos e ingresos) del usuario: registrar, consultar con filtros, corregir y borrar.
 *
 * @author jmedina
 */
@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    /** Movimiento tal como lo ve el front. */
    public record Transaction(long id, long categoryId, String categoryName, String type,
                              BigDecimal amount, LocalDate occurredOn, String description) {
    }

    /** Datos para crear o corregir un movimiento. */
    public record TransactionRequest(
            @NotNull(message = "La categoría es obligatoria") Long categoryId,
            @NotNull(message = "El monto es obligatorio")
            @DecimalMin(value = "0.01", message = "El monto debe ser mayor que cero")
            @Digits(integer = 12, fraction = 2, message = "El monto admite hasta 2 decimales") BigDecimal amount,
            @NotNull(message = "La fecha es obligatoria") LocalDate occurredOn,
            @Size(max = 200, message = "Máximo 200 caracteres") String description) {
    }

    private static final String SELECT = """
            SELECT t.id, t.category_id, c.name AS category_name, c.type, t.amount, t.occurred_on, t.description
            FROM transactions t JOIN categories c ON c.id = t.category_id""";

    private final JdbcClient jdbc;
    private final CategoryRepository categories;

    /** @author jmedina */
    public TransactionController(JdbcClient jdbc, CategoryRepository categories) {
        this.jdbc = jdbc;
        this.categories = categories;
    }

    /** Lista los movimientos del usuario, del más reciente al más antiguo, con filtros opcionales. @author jmedina */
    @GetMapping
    public List<Transaction> list(@RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth month,
                                  @RequestParam(required = false) Long categoryId,
                                  @RequestParam(required = false) String type) {
        LocalDate from = month == null ? LocalDate.of(1900, 1, 1) : month.atDay(1);
        LocalDate to = month == null ? LocalDate.of(2999, 1, 1) : month.plusMonths(1).atDay(1);
        return jdbc.sql(SELECT + " " + """
                WHERE t.user_id = :u AND t.occurred_on >= :from AND t.occurred_on < :to
                   AND (CAST(:cat AS BIGINT) IS NULL OR t.category_id = :cat)
                   AND (CAST(:type AS VARCHAR) IS NULL OR c.type = :type)
                 ORDER BY t.occurred_on DESC, t.id DESC""")
                .param("u", CurrentUser.id()).param("from", from).param("to", to)
                .param("cat", categoryId).param("type", type)
                .query(Transaction.class).list();
    }

    /** Registra un movimiento; la categoría debe ser del usuario. @author jmedina */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Transaction create(@Valid @RequestBody TransactionRequest req) {
        long user = CurrentUser.id();
        requireOwnCategory(user, req.categoryId());
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.sql("""
                INSERT INTO transactions (user_id, category_id, amount, occurred_on, description)
                VALUES (:u, :c, :a, :d, :desc)""")
                .param("u", user).param("c", req.categoryId()).param("a", req.amount())
                .param("d", req.occurredOn()).param("desc", req.description())
                .update(keys, "id");
        return find(user, keys.getKey().longValue());
    }

    /** Corrige un movimiento existente. @author jmedina */
    @PutMapping("/{id}")
    public Transaction update(@PathVariable long id, @Valid @RequestBody TransactionRequest req) {
        long user = CurrentUser.id();
        requireOwnCategory(user, req.categoryId());
        int rows = jdbc.sql("""
                UPDATE transactions SET category_id = :c, amount = :a, occurred_on = :d, description = :desc
                WHERE id = :id AND user_id = :u""")
                .param("c", req.categoryId()).param("a", req.amount()).param("d", req.occurredOn())
                .param("desc", req.description()).param("id", id).param("u", user).update();
        if (rows == 0) {
            throw new NotFoundException("Movimiento no encontrado");
        }
        return find(user, id);
    }

    /** Borra un movimiento. @author jmedina */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        int rows = jdbc.sql("DELETE FROM transactions WHERE id = :id AND user_id = :u")
                .param("id", id).param("u", CurrentUser.id()).update();
        if (rows == 0) {
            throw new NotFoundException("Movimiento no encontrado");
        }
    }

    private void requireOwnCategory(long user, long categoryId) {
        categories.typeOf(user, categoryId).orElseThrow(() -> new NotFoundException("Categoría no encontrada"));
    }

    private Transaction find(long user, long id) {
        return jdbc.sql(SELECT + " WHERE t.id = :id AND t.user_id = :u")
                .param("id", id).param("u", user).query(Transaction.class).optional()
                .orElseThrow(() -> new NotFoundException("Movimiento no encontrado"));
    }
}
