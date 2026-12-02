package pe.upc.fiadito.tiendas;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.upc.fiadito.auditoria.AuditoriaService;
import pe.upc.fiadito.iam.UsuarioActual;
import pe.upc.fiadito.shared.Estados.*;
import pe.upc.fiadito.shared.NegocioException;
import pe.upc.fiadito.shared.NoEncontradoException;
import pe.upc.fiadito.tiendas.TiendaDtos.*;

import java.math.RoundingMode;
import java.util.List;

/**
 * Configuración de la tienda del usuario y su catálogo de productos y servicios.
 */
@Service
public class NegocioTiendaService {

    private static final int MAX_IMAGEN = 2_800_000;

    private final TiendaRepository tiendas;
    private final ConfigTiendaRepository configs;
    private final ZonaInfluenciaRepository zonas;
    private final CategoriaRepository categorias;
    private final UnidadMedidaRepository unidades;
    private final ItemRepository items;
    private final AuditoriaService auditoria;

    public NegocioTiendaService(TiendaRepository tiendas, ConfigTiendaRepository configs, ZonaInfluenciaRepository zonas,
                                CategoriaRepository categorias, UnidadMedidaRepository unidades, ItemRepository items,
                                AuditoriaService auditoria) {
        this.tiendas = tiendas;
        this.configs = configs;
        this.zonas = zonas;
        this.categorias = categorias;
        this.unidades = unidades;
        this.items = items;
        this.auditoria = auditoria;
    }

    public Tienda tiendaActual() {
        return tiendas.findById(UsuarioActual.idTienda()).orElseThrow(() -> new NoEncontradoException("La tienda no existe"));
    }

    public ConfigTienda configDe(Long idTienda) {
        return configs.findByTiendaId(idTienda).orElseThrow(() -> new NoEncontradoException("La tienda no tiene configuración"));
    }

    @Transactional(readOnly = true)
    public ConfigResponse config() {
        Tienda t = tiendaActual();
        ConfigTienda c = configDe(t.getId());
        return new ConfigResponse(t.getId(), t.getNombre(), t.getRuc(), t.getRubro().getNombre(), t.getDireccion(),
                c.getTipoItems().name(), c.isControlaStock(), c.getMonedaDef().name(), c.getTasaDef(),
                c.getDiaCorteDef(), c.getHoraCorteDef(), c.getDiaPagoDef(),
                zonas.findByTiendaIdOrderByDistritoAsc(t.getId()).stream().map(z -> new Opcion(z.getId(), z.getDistrito())).toList(),
                categorias.findByTiendaIdOrderByNombreAsc(t.getId()).stream().map(k -> new Opcion(k.getId(), k.getNombre())).toList(),
                unidades.findAllByOrderByNombreAsc().stream().map(u -> new Opcion(u.getId(), u.getNombre())).toList());
    }

    @Transactional
    public ConfigResponse guardarConfig(ConfigRequest req) {
        if (req.diaPagoDef() <= req.diaCorteDef()) {
            throw new NegocioException("El día de pago debe ser posterior al día de corte");
        }
        ConfigTienda c = configDe(UsuarioActual.idTienda());
        c.setTipoItems(TipoItems.valueOf(req.tipoItems()));
        c.setControlaStock(req.controlaStock());
        c.setMonedaDef(Moneda.valueOf(req.monedaDef()));
        c.setTasaDef(req.tasaDef());
        c.setDiaCorteDef((short) req.diaCorteDef());
        c.setHoraCorteDef(req.horaCorteDef());
        c.setDiaPagoDef((short) req.diaPagoDef());
        auditoria.registrar("CONFIG_TIENDA", "CONFIG_TIENDA", c.getId(), null,
                AuditoriaService.datos("corte", req.diaCorteDef(), "pago", req.diaPagoDef(), "moneda", req.monedaDef()));
        return config();
    }

    @Transactional
    public Opcion agregarZona(String distrito) {
        Tienda t = tiendaActual();
        if (zonas.existsByTiendaIdAndDistritoIgnoreCase(t.getId(), distrito.trim())) {
            throw new NegocioException("El distrito ya está en tu zona de influencia");
        }
        ZonaInfluencia z = zonas.save(new ZonaInfluencia(t, distrito.trim()));
        return new Opcion(z.getId(), z.getDistrito());
    }

    @Transactional
    public void quitarZona(Long id) {
        ZonaInfluencia z = zonas.findById(id).filter(x -> x.getTienda().getId().equals(UsuarioActual.idTienda()))
                .orElseThrow(() -> new NoEncontradoException("La zona no existe"));
        zonas.delete(z);
    }

    @Transactional
    public Opcion agregarCategoria(String nombre) {
        Categoria k = categorias.save(new Categoria(tiendaActual(), nombre.trim()));
        return new Opcion(k.getId(), k.getNombre());
    }

    @Transactional
    public void quitarCategoria(Long id) {
        Long idTienda = UsuarioActual.idTienda();
        Categoria k = categorias.findById(id).filter(x -> x.getTienda().getId().equals(idTienda))
                .orElseThrow(() -> new NoEncontradoException("La categoría no existe"));
        boolean usada = items.findByTiendaIdOrderByNombreAsc(idTienda).stream()
                .anyMatch(i -> i.getCategoria().getId().equals(id));
        if (usada) {
            throw new NegocioException("La categoría tiene productos; muévelos antes de quitarla");
        }
        categorias.delete(k);
    }

    @Transactional
    public Opcion agregarUnidad(String nombre) {
        UnidadMedida u = unidades.findByNombreIgnoreCase(nombre.trim())
                .orElseGet(() -> unidades.save(new UnidadMedida(nombre.trim().toLowerCase())));
        return new Opcion(u.getId(), u.getNombre());
    }

    // ---------- Catálogo ----------

    @Transactional(readOnly = true)
    public List<ItemResponse> listarItems(boolean incluirBajas) {
        Long idTienda = UsuarioActual.idTienda();
        List<Item> lista = incluirBajas ? items.findByTiendaIdOrderByNombreAsc(idTienda)
                : items.findByTiendaIdAndEstadoOrderByNombreAsc(idTienda, EstadoRegistro.ACTIVO);
        return lista.stream().map(NegocioTiendaService::respuesta).toList();
    }

    @Transactional
    public ItemResponse crearItem(ItemRequest req) {
        Item i = new Item();
        i.setTienda(tiendaActual());
        aplicar(i, req);
        i = items.save(i);
        auditoria.registrar("ALTA_ITEM", "ITEM", i.getId(), null,
                AuditoriaService.datos("nombre", i.getNombre(), "precio_credito", i.getPrecioCredito()));
        return respuesta(i);
    }

    @Transactional
    public ItemResponse editarItem(Long id, ItemRequest req) {
        Item i = items.findByIdAndTiendaId(id, UsuarioActual.idTienda())
                .orElseThrow(() -> new NoEncontradoException("El producto no existe"));
        var antes = AuditoriaService.datos("nombre", i.getNombre(), "precio_contado", i.getPrecioContado(),
                "precio_credito", i.getPrecioCredito(), "permite_cuotas", i.isPermiteCuotas());
        aplicar(i, req);
        auditoria.registrar("EDITAR_ITEM", "ITEM", id, antes, AuditoriaService.datos("nombre", i.getNombre(),
                "precio_contado", i.getPrecioContado(), "precio_credito", i.getPrecioCredito(), "permite_cuotas", i.isPermiteCuotas()));
        return respuesta(i);
    }

    @Transactional
    public ItemResponse cambiarEstadoItem(Long id, String estado) {
        Item i = items.findByIdAndTiendaId(id, UsuarioActual.idTienda())
                .orElseThrow(() -> new NoEncontradoException("El producto no existe"));
        i.setEstado(EstadoRegistro.valueOf(estado));
        auditoria.registrar(i.getEstado() == EstadoRegistro.BAJA ? "BAJA_ITEM" : "REACTIVAR_ITEM", "ITEM", id, null,
                AuditoriaService.datos("estado", i.getEstado()));
        return respuesta(i);
    }

    private void aplicar(Item i, ItemRequest req) {
        Long idTienda = i.getTienda().getId();
        if (req.precioCredito().compareTo(req.precioContado()) < 0) {
            throw new NegocioException("El precio crédito no puede ser menor que el precio contado");
        }
        if (req.imagen() != null && !req.imagen().isBlank()) {
            if (!req.imagen().startsWith("data:image/jpeg") && !req.imagen().startsWith("data:image/png")) {
                throw new NegocioException("La imagen debe ser JPG o PNG");
            }
            if (req.imagen().length() > MAX_IMAGEN) {
                throw new NegocioException("La imagen debe pesar como máximo 2 MB");
            }
        }
        Categoria k = categorias.findById(req.idCategoria()).filter(x -> x.getTienda().getId().equals(idTienda))
                .orElseThrow(() -> new NoEncontradoException("La categoría no existe"));
        UnidadMedida u = unidades.findById(req.idUnidad())
                .orElseThrow(() -> new NoEncontradoException("La unidad de medida no existe"));
        i.setTipo(TipoItem.valueOf(req.tipo()));
        i.setNombre(req.nombre().trim());
        i.setMarca(req.marca());
        i.setProveedor(req.proveedor());
        i.setDescripcion(req.descripcion());
        i.setCategoria(k);
        i.setUnidad(u);
        if (req.imagen() != null && !req.imagen().isBlank()) {
            i.setImagen(req.imagen());
        }
        i.setPrecioContado(req.precioContado().setScale(2, RoundingMode.HALF_UP));
        i.setPrecioCredito(req.precioCredito().setScale(2, RoundingMode.HALF_UP));
        i.setPermiteCuotas(req.permiteCuotas());
        i.setStock(req.stock());
    }

    public static ItemResponse respuesta(Item i) {
        return new ItemResponse(i.getId(), i.getTipo().name(), i.getNombre(), i.getMarca(), i.getProveedor(),
                i.getDescripcion(), i.getCategoria().getId(), i.getCategoria().getNombre(), i.getUnidad().getId(),
                i.getUnidad().getNombre(), i.getImagen(), i.getPrecioContado(), i.getPrecioCredito(),
                i.isPermiteCuotas(), i.getStock(), i.getEstado().name());
    }
}
