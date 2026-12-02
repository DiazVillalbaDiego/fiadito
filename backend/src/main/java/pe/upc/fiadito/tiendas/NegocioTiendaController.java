package pe.upc.fiadito.tiendas;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pe.upc.fiadito.plataforma.PlataformaDtos.EstadoRequest;
import pe.upc.fiadito.tiendas.TiendaDtos.*;

import java.util.List;

/**
 * Endpoints de configuración de la tienda y del catálogo (administrador del negocio).
 */
@RestController
@RequestMapping("/api/negocio")
public class NegocioTiendaController {

    private final NegocioTiendaService service;

    public NegocioTiendaController(NegocioTiendaService service) {
        this.service = service;
    }

    @GetMapping("/config")
    public ConfigResponse config() {
        return service.config();
    }

    @PutMapping("/config")
    public ConfigResponse guardarConfig(@Valid @RequestBody ConfigRequest req) {
        return service.guardarConfig(req);
    }

    @PostMapping("/zonas")
    public Opcion agregarZona(@Valid @RequestBody NombreRequest req) {
        return service.agregarZona(req.nombre());
    }

    @DeleteMapping("/zonas/{id}")
    public ResponseEntity<Void> quitarZona(@PathVariable Long id) {
        service.quitarZona(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/categorias")
    public Opcion agregarCategoria(@Valid @RequestBody NombreRequest req) {
        return service.agregarCategoria(req.nombre());
    }

    @DeleteMapping("/categorias/{id}")
    public ResponseEntity<Void> quitarCategoria(@PathVariable Long id) {
        service.quitarCategoria(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/unidades")
    public Opcion agregarUnidad(@Valid @RequestBody NombreRequest req) {
        return service.agregarUnidad(req.nombre());
    }

    @GetMapping("/items")
    public List<ItemResponse> items(@RequestParam(defaultValue = "false") boolean todos) {
        return service.listarItems(todos);
    }

    @PostMapping("/items")
    public ItemResponse crearItem(@Valid @RequestBody ItemRequest req) {
        return service.crearItem(req);
    }

    @PutMapping("/items/{id}")
    public ItemResponse editarItem(@PathVariable Long id, @Valid @RequestBody ItemRequest req) {
        return service.editarItem(id, req);
    }

    @PatchMapping("/items/{id}/estado")
    public ItemResponse estadoItem(@PathVariable Long id, @Valid @RequestBody EstadoRequest req) {
        return service.cambiarEstadoItem(id, req.estado());
    }
}
