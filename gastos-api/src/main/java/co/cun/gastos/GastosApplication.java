package co.cun.gastos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada de Cuentas Claras, la API de control de gastos personales.
 *
 * @author jmedina
 */
@SpringBootApplication
public class GastosApplication {

    /** Arranca la aplicación. @author jmedina */
    public static void main(String[] args) {
        SpringApplication.run(GastosApplication.class, args);
    }
}
