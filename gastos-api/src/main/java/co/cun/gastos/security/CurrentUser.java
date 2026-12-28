package co.cun.gastos.security;

import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Acceso al id del usuario que hizo la petición (el que venía dentro del token).
 *
 * @author jmedina
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    /** Id del usuario autenticado. @author jmedina */
    public static long id() {
        return (Long) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }
}
