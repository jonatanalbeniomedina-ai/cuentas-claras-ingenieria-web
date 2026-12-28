package co.cun.gastos.common;

/**
 * El recurso pedido no existe o no pertenece al usuario (se responde igual para no revelar datos ajenos).
 *
 * @author jmedina
 */
public class NotFoundException extends RuntimeException {

    /** @author jmedina */
    public NotFoundException(String message) {
        super(message);
    }
}
