package co.edu.udistrital.chibchaweb;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada de la API REST de ChibchaWeb.
 * La interfaz web (src/main/resources/static) se sirve en http://localhost:8080
 */
@SpringBootApplication
public class ChibchaWebApplication {
    public static void main(String[] args) {
        SpringApplication.run(ChibchaWebApplication.class, args);
    }
}
