package co.cun.gastos.budget;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

/**
 * Calcula cuánto lleva gastado cada presupuesto del mes y en qué nivel está (normal, cerca del límite o excedido).
 *
 * @author jmedina
 */
@Service
public class BudgetService {

    /** Porcentaje del límite desde el cual se avisa que el presupuesto está cerca de agotarse. */
    static final BigDecimal WARNING_PERCENT = new BigDecimal("80");

    /** Estado de un presupuesto en un mes. level: OK, WARNING o EXCEEDED. */
    public record BudgetStatus(long id, long categoryId, String categoryName, String month,
                               BigDecimal limitAmount, BigDecimal spent, BigDecimal percentage, String level) {
    }

    private final JdbcClient jdbc;

    /** @author jmedina */
    public BudgetService(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Presupuestos del mes con lo gastado en cada categoría. @author jmedina */
    public List<BudgetStatus> statusOf(long userId, YearMonth month) {
        LocalDate from = month.atDay(1);
        LocalDate to = month.plusMonths(1).atDay(1);
        return jdbc.sql("""
                SELECT b.id, b.category_id, c.name AS category_name, b.limit_amount,
                       COALESCE(SUM(t.amount), 0) AS spent
                FROM budgets b
                JOIN categories c ON c.id = b.category_id
                LEFT JOIN transactions t ON t.category_id = b.category_id AND t.user_id = b.user_id
                     AND t.occurred_on >= :from AND t.occurred_on < :to
                WHERE b.user_id = :u AND b.period = :m
                GROUP BY b.id, b.category_id, c.name, b.limit_amount
                ORDER BY c.name""")
                .param("u", userId).param("m", month.toString()).param("from", from).param("to", to)
                .query((rs, i) -> build(rs.getLong("id"), rs.getLong("category_id"), rs.getString("category_name"),
                        month.toString(), rs.getBigDecimal("limit_amount"), rs.getBigDecimal("spent")))
                .list();
    }

    /** Arma el estado calculando el porcentaje y el nivel de alerta. @author jmedina */
    BudgetStatus build(long id, long categoryId, String name, String month, BigDecimal limit, BigDecimal spent) {
        BigDecimal percentage = spent.multiply(BigDecimal.valueOf(100)).divide(limit, 1, RoundingMode.HALF_UP);
        String level = spent.compareTo(limit) > 0 ? "EXCEEDED"
                : percentage.compareTo(WARNING_PERCENT) >= 0 ? "WARNING" : "OK";
        return new BudgetStatus(id, categoryId, name, month, limit, spent, percentage, level);
    }
}
