package co.cun.gastos.common;

import org.springframework.http.HttpStatus;

/**
 * Una regla de negocio no se cumple; lleva el código HTTP con el que debe responderse.
 *
 * @author jmedina
 */
public class BusinessException extends RuntimeException {

    private final HttpStatus status;

    /** @author jmedina */
    public BusinessException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    /** Código HTTP asociado. @author jmedina */
    public HttpStatus status() {
        return status;
    }
}
