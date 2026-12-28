package co.cun.gastos.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Lee el encabezado "Authorization: Bearer ..." y, si el token es válido, deja al usuario autenticado.
 *
 * @author jmedina
 */
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwt;

    /** @author jmedina */
    public JwtAuthFilter(JwtService jwt) {
        this.jwt = jwt;
    }

    /** Si hay un token válido, guarda el id del usuario como identidad de la petición. @author jmedina */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            jwt.userIdFrom(header.substring(7)).ifPresent(id -> SecurityContextHolder.getContext()
                    .setAuthentication(new UsernamePasswordAuthenticationToken(id, null, List.of())));
        }
        chain.doFilter(request, response);
    }
}
