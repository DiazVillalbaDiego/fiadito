package pe.upc.fiadito;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Punto de entrada de la API de Fiadito.
 */
@SpringBootApplication
@EnableScheduling
public class FiaditoApplication {

    public static void main(String[] args) {
        SpringApplication.run(FiaditoApplication.class, args);
    }
}
