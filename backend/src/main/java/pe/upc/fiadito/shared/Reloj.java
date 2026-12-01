package pe.upc.fiadito.shared;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Fecha y hora actuales en la zona horaria de Lima.
 */
@Component
public class Reloj {

    private final ZoneId zona;

    public Reloj(@Value("${app.zona-horaria}") String zona) {
        this.zona = ZoneId.of(zona);
    }

    public LocalDate hoy() {
        return LocalDate.now(zona);
    }

    public LocalDateTime ahora() {
        return LocalDateTime.now(zona);
    }
}
