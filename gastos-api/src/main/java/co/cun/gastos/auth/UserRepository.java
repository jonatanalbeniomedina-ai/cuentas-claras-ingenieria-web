package co.cun.gastos.auth;

import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

/**
 * Acceso a la tabla de usuarios y a las categorías iniciales que se les crean al registrarse.
 *
 * @author jmedina
 */
@Repository
public class UserRepository {

    /** Fila mínima de un usuario para validar su inicio de sesión. */
    public record UserRow(long id, String name, String passwordHash) {
    }

    private static final List<String> EXPENSE_DEFAULTS =
            List.of("Alimentación", "Transporte", "Vivienda", "Servicios", "Salud", "Ocio");
    private static final List<String> INCOME_DEFAULTS = List.of("Salario", "Otros ingresos");

    private final JdbcClient jdbc;

    /** @author jmedina */
    public UserRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Crea el usuario y devuelve su id. Falla con DuplicateKeyException si el correo ya existe. @author jmedina */
    public long create(String name, String email, String passwordHash) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.sql("INSERT INTO users (name, email, password_hash) VALUES (:name, :email, :hash)")
                .param("name", name).param("email", email).param("hash", passwordHash)
                .update(keys, "id");
        return keys.getKey().longValue();
    }

    /** Busca un usuario por correo. @author jmedina */
    public Optional<UserRow> findByEmail(String email) {
        return jdbc.sql("SELECT id, name, password_hash FROM users WHERE email = :email")
                .param("email", email).query(UserRow.class).optional();
    }

    /** Deja listas unas categorías comunes para que el usuario pueda empezar de inmediato. @author jmedina */
    public void seedCategories(long userId) {
        EXPENSE_DEFAULTS.forEach(n -> insertCategory(userId, n, "EXPENSE"));
        INCOME_DEFAULTS.forEach(n -> insertCategory(userId, n, "INCOME"));
    }

    private void insertCategory(long userId, String name, String type) {
        jdbc.sql("INSERT INTO categories (user_id, name, type) VALUES (:u, :n, :t)")
                .param("u", userId).param("n", name).param("t", type).update();
    }
}
