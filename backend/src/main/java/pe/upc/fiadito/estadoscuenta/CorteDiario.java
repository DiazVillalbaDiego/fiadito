package pe.upc.fiadito.estadoscuenta;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import pe.upc.fiadito.shared.Reloj;

/**
 * Tarea diaria: a las 00:10 genera los estados de cuenta de los clientes cuyo corte fue ayer a las 23:59.
 */
@Component
public class CorteDiario {

    private final EstadoCuentaService service;
    private final Reloj reloj;

    public CorteDiario(EstadoCuentaService service, Reloj reloj) {
        this.service = service;
        this.reloj = reloj;
    }

    @Scheduled(cron = "0 10 0 * * *", zone = "America/Lima")
    public void ejecutar() {
        service.generarTodos(reloj.hoy().minusDays(1));
    }
}
