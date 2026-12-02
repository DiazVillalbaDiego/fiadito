package pe.upc.fiadito.plataforma;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.upc.fiadito.plataforma.PlataformaDtos.ParametroResponse;
import pe.upc.fiadito.shared.Reloj;

/**
 * Tasa máxima vigente, visible para cualquier usuario con sesión.
 */
@RestController
@RequestMapping("/api/parametros")
public class ParametroController {

    private final ParametroService service;
    private final Reloj reloj;

    public ParametroController(ParametroService service, Reloj reloj) {
        this.service = service;
        this.reloj = reloj;
    }

    @GetMapping("/vigente")
    public ParametroResponse vigente() {
        return PlataformaService.respuesta(service.vigente(), reloj.hoy());
    }
}
