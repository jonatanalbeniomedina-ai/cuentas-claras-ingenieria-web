package co.cun.gastos.category;

import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Consultas compartidas sobre categorías, usadas por movimientos y presupuestos.
 *
 * @author jmedina
 */
@Repository
public class CategoryRepository {

    private final JdbcClient jdbc;

    /** @author jmedina */
    public CategoryRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Tipo (EXPENSE o INCOME) de la categoría, solo si pertenece al usuario; si no, vacío. @author jmedina */
    public Optional<String> typeOf(long userId, long categoryId) {
        return jdbc.sql("SELECT type FROM categories WHERE id = :id AND user_id = :u")
                .param("id", categoryId).param("u", userId).query(String.class).optional();
    }
}
