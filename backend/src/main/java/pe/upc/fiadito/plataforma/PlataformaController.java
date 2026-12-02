package pe.upc.fiadito.plataforma;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pe.upc.fiadito.plataforma.PlataformaDtos.*;

import java.util.List;

/**
 * Endpoints del administrador de la plataforma.
 */
@RestController
@RequestMapping("/api/plataforma")
public class PlataformaController {

    private final PlataformaService service;

    public PlataformaController(PlataformaService service) {
        this.service = service;
    }

    @GetMapping("/resumen")
    public Resumen resumen() {
        return service.resumenPlataforma();
    }

    @GetMapping("/tiendas")
    public List<TiendaResumen> tiendas() {
        return service.listarTiendas();
    }

    @PostMapping("/tiendas")
    public TiendaCreada crearTienda(@Valid @RequestBody TiendaRequest req) {
        return service.crearTienda(req);
    }

    @PutMapping("/tiendas/{id}")
    public TiendaResumen editarTienda(@PathVariable Long id, @Valid @RequestBody TiendaRequest req) {
        return service.editarTienda(id, req);
    }

    @PatchMapping("/tiendas/{id}/estado")
    public TiendaResumen estadoTienda(@PathVariable Long id, @Valid @RequestBody EstadoRequest req) {
        return service.cambiarEstadoTienda(id, req.estado());
    }

    @GetMapping("/rubros")
    public List<RubroResumen> rubros() {
        return service.listarRubros();
    }

    @PostMapping("/rubros")
    public RubroResumen crearRubro(@Valid @RequestBody RubroRequest req) {
        return service.crearRubro(req);
    }

    @PatchMapping("/rubros/{id}/estado")
    public ResponseEntity<Void> estadoRubro(@PathVariable Long id, @Valid @RequestBody EstadoRequest req) {
        service.cambiarEstadoRubro(id, req.estado());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/parametros")
    public List<ParametroResponse> parametros() {
        return service.listarParametros();
    }

    @PostMapping("/parametros")
    public ParametroResponse crearParametro(@Valid @RequestBody ParametroRequest req) {
        return service.crearParametro(req);
    }

    @GetMapping("/usuarios-bloqueados")
    public List<UsuarioBloqueado> bloqueados() {
        return service.bloqueados();
    }

    @PatchMapping("/usuarios/{id}/desbloquear")
    public ResponseEntity<Void> desbloquear(@PathVariable Long id) {
        service.desbloquear(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/auditoria")
    public Pagina<AuditoriaFila> auditoria(@RequestParam(required = false) String operacion,
                                           @RequestParam(defaultValue = "0") int pagina) {
        return service.auditoria(operacion, pagina);
    }
}
