package co.cun.gastos.auth;

import co.cun.gastos.common.BusinessException;
import co.cun.gastos.security.JwtService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Registro de usuarios e inicio de sesión. Devuelve un token que el front envía en cada petición.
 *
 * @author jmedina
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    /** Datos para crear una cuenta. */
    public record RegisterRequest(
            @NotBlank(message = "El nombre es obligatorio") @Size(max = 100) String name,
            @NotBlank(message = "El correo es obligatorio") @Email(message = "El correo no es válido") @Size(max = 150) String email,
            @NotBlank(message = "La contraseña es obligatoria") @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres") String password) {
    }

    /** Datos para iniciar sesión. */
    public record LoginRequest(@NotBlank String email, @NotBlank String password) {
    }

    /** Respuesta con el token y el nombre para mostrar en pantalla. */
    public record AuthResponse(String token, String name) {
    }

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    /** @author jmedina */
    public AuthController(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    /** Crea la cuenta (con categorías iniciales) y deja la sesión abierta. @author jmedina */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public AuthResponse register(@Valid @RequestBody RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        long id = users.create(req.name().trim(), email, encoder.encode(req.password()));
        users.seedCategories(id);
        return new AuthResponse(jwt.create(id), req.name().trim());
    }

    /** Valida correo y contraseña; el mensaje de error no dice cuál de los dos falló. @author jmedina */
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        var user = users.findByEmail(req.email().trim().toLowerCase())
                .filter(u -> encoder.matches(req.password(), u.passwordHash()))
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos"));
        return new AuthResponse(jwt.create(user.id()), user.name());
    }
}
