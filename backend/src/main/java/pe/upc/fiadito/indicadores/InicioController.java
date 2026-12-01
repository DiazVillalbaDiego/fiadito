package pe.upc.fiadito.indicadores;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * Indicadores de la pantalla de inicio del administrador del negocio.
 */
@RestController
@RequestMapping("/api/negocio/inicio")
public class InicioController {

    private final InicioService service;

    public InicioController(InicioService service) {
        this.service = service;
    }

    @GetMapping
    public InicioService.Inicio inicio(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hoy) {
        return service.inicio(hoy);
    }
}
