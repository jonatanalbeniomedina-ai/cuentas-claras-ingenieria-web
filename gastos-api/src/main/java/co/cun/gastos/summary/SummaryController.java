package co.cun.gastos.summary;

import co.cun.gastos.security.CurrentUser;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Resumen mensual: ingresos, gastos, balance y gasto por categoría (lo que alimenta las gráficas del front).
 *
 * @author jmedina
 */
@RestController
@RequestMapping("/api/summary")
public class SummaryController {

    /** Total gastado en una categoría. */
    public record CategoryTotal(String categoryName, BigDecimal total) {
    }

    /** Resumen del mes. */
    public record Summary(String month, BigDecimal income, BigDecimal expenses, BigDecimal balance,
                          List<CategoryTotal> expensesByCategory) {
    }

    private final JdbcClient jdbc;

    /** @author jmedina */
    public SummaryController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Calcula el resumen del mes pedido (por defecto el actual). @author jmedina */
    @GetMapping
    public Summary summary(@RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth month) {
        long user = CurrentUser.id();
        YearMonth m = month == null ? YearMonth.now() : month;
        LocalDate from = m.atDay(1);
        LocalDate to = m.plusMonths(1).atDay(1);
        BigDecimal income = totalOf(user, "INCOME", from, to);
        BigDecimal expenses = totalOf(user, "EXPENSE", from, to);
        List<CategoryTotal> byCategory = jdbc.sql("""
                SELECT c.name AS category_name, SUM(t.amount) AS total
                FROM transactions t JOIN categories c ON c.id = t.category_id
                WHERE t.user_id = :u AND c.type = 'EXPENSE' AND t.occurred_on >= :from AND t.occurred_on < :to
                GROUP BY c.name ORDER BY total DESC""")
                .param("u", user).param("from", from).param("to", to).query(CategoryTotal.class).list();
        return new Summary(m.toString(), income, expenses, income.subtract(expenses), byCategory);
    }

    private BigDecimal totalOf(long user, String type, LocalDate from, LocalDate to) {
        return jdbc.sql("""
                SELECT COALESCE(SUM(t.amount), 0) FROM transactions t JOIN categories c ON c.id = t.category_id
                WHERE t.user_id = :u AND c.type = :type AND t.occurred_on >= :from AND t.occurred_on < :to""")
                .param("u", user).param("type", type).param("from", from).param("to", to)
                .query(BigDecimal.class).single();
    }
}
