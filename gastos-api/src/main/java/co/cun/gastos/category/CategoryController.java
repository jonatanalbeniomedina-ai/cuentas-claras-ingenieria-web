package co.cun.gastos.category;

import co.cun.gastos.common.NotFoundException;
import co.cun.gastos.security.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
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
 * Categorías de gastos e ingresos de cada usuario (cada quien solo ve las suyas).
 *
 * @author jmedina
 */
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    /** Categoría tal como la ve el front. */
    public record Category(long id, String name, String type) {
    }

    /** Datos para crear o renombrar una categoría. */
    public record CategoryRequest(
            @NotBlank(message = "El nombre es obligatorio") @Size(max = 60, message = "Máximo 60 caracteres") String name,
            @NotBlank @Pattern(regexp = "EXPENSE|INCOME", message = "El tipo debe ser EXPENSE o INCOME") String type) {
    }

    private final JdbcClient jdbc;

    /** @author jmedina */
    public CategoryController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Lista las categorías del usuario, con filtro opcional por tipo. @author jmedina */
    @GetMapping
    public List<Category> list(@RequestParam(required = false) String type) {
        return jdbc.sql("""
                SELECT id, name, type FROM categories
                WHERE user_id = :u AND (CAST(:type AS VARCHAR) IS NULL OR type = :type) ORDER BY type, name""")
                .param("u", CurrentUser.id()).param("type", type).query(Category.class).list();
    }

    /** Crea una categoría; si ya existe una igual responde 409. @author jmedina */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Category create(@Valid @RequestBody CategoryRequest req) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.sql("INSERT INTO categories (user_id, name, type) VALUES (:u, :n, :t)")
                .param("u", CurrentUser.id()).param("n", req.name().trim()).param("t", req.type())
                .update(keys, "id");
        return new Category(keys.getKey().longValue(), req.name().trim(), req.type());
    }

    /** Cambia el nombre de la categoría; el tipo debe coincidir con el que ya tiene. @author jmedina */
    @PutMapping("/{id}")
    public Category rename(@PathVariable long id, @Valid @RequestBody CategoryRequest req) {
        int rows = jdbc.sql("UPDATE categories SET name = :n WHERE id = :id AND user_id = :u AND type = :t")
                .param("n", req.name().trim()).param("id", id).param("u", CurrentUser.id()).param("t", req.type())
                .update();
        if (rows == 0) {
            throw new NotFoundException("Categoría no encontrada");
        }
        return new Category(id, req.name().trim(), req.type());
    }

    /** Borra una categoría; si tiene movimientos, la base lo impide y se responde 409. @author jmedina */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        int rows = jdbc.sql("DELETE FROM categories WHERE id = :id AND user_id = :u")
                .param("id", id).param("u", CurrentUser.id()).update();
        if (rows == 0) {
            throw new NotFoundException("Categoría no encontrada");
        }
    }
}
