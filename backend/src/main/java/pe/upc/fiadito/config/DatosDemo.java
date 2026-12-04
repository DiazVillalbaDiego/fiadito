package pe.upc.fiadito.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import pe.upc.fiadito.clientes.ClienteDtos.ClienteRequest;
import pe.upc.fiadito.clientes.ClienteRepository;
import pe.upc.fiadito.clientes.ClienteService;
import pe.upc.fiadito.estadoscuenta.EstadoCuentaService;
import pe.upc.fiadito.iam.Usuario;
import pe.upc.fiadito.iam.UsuarioAutenticado;
import pe.upc.fiadito.iam.UsuarioRepository;
import pe.upc.fiadito.plataforma.ParametroGlobal;
import pe.upc.fiadito.plataforma.ParametroGlobalRepository;
import pe.upc.fiadito.plataforma.Rubro;
import pe.upc.fiadito.plataforma.RubroRepository;
import pe.upc.fiadito.shared.Estados.Perfil;
import pe.upc.fiadito.shared.Estados.TipoItem;
import pe.upc.fiadito.tiendas.*;
import pe.upc.fiadito.ventas.VentaDtos.ItemVenta;
import pe.upc.fiadito.ventas.VentaDtos.VentaRequest;
import pe.upc.fiadito.ventas.VentaService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Carga datos de demostración (los de los juegos de prueba 1 y 2) cuando la base está vacía.
 * Las contraseñas salen de la variable SEED_CLAVE; si no está, no se carga nada.
 */
@Component
public class DatosDemo implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosDemo.class);

    private final boolean habilitado;
    private final String clave;
    private final UsuarioRepository usuarios;
    private final RubroRepository rubros;
    private final ParametroGlobalRepository parametros;
    private final UnidadMedidaRepository unidades;
    private final TiendaRepository tiendas;
    private final ConfigTiendaRepository configs;
    private final ZonaInfluenciaRepository zonas;
    private final CategoriaRepository categorias;
    private final ItemRepository items;
    private final ClienteRepository clientes;
    private final ClienteService clienteService;
    private final VentaService ventaService;
    private final EstadoCuentaService estadoService;
    private final PasswordEncoder encoder;
    private final TransactionTemplate tx;

    public DatosDemo(@Value("${app.seed.habilitado}") boolean habilitado, @Value("${app.seed.clave}") String clave,
                     UsuarioRepository usuarios, RubroRepository rubros, ParametroGlobalRepository parametros,
                     UnidadMedidaRepository unidades, TiendaRepository tiendas, ConfigTiendaRepository configs,
                     ZonaInfluenciaRepository zonas, CategoriaRepository categorias, ItemRepository items,
                     ClienteRepository clientes, ClienteService clienteService, VentaService ventaService,
                     EstadoCuentaService estadoService, PasswordEncoder encoder, TransactionTemplate tx) {
        this.habilitado = habilitado;
        this.clave = clave;
        this.usuarios = usuarios;
        this.rubros = rubros;
        this.parametros = parametros;
        this.unidades = unidades;
        this.tiendas = tiendas;
        this.configs = configs;
        this.zonas = zonas;
        this.categorias = categorias;
        this.items = items;
        this.clientes = clientes;
        this.clienteService = clienteService;
        this.ventaService = ventaService;
        this.estadoService = estadoService;
        this.encoder = encoder;
        this.tx = tx;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!habilitado || usuarios.count() > 0) {
            return;
        }
        if (clave == null || clave.isBlank()) {
            log.warn("Base vacía: define SEED_CLAVE para cargar los datos de demostración");
            return;
        }
        try {
            cargar();
            log.info("Datos de demostración cargados");
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private void cargar() {
        Map<String, Item> it = new HashMap<>();
        Tienda[] tienda = new Tienda[1];
        tx.executeWithoutResult(s -> {
            for (String u : List.of("unidad", "kg", "docena", "paquete", "litro", "sesión")) {
                unidades.save(new UnidadMedida(u));
            }
            String[][] rs = {{"Bodega", "unidad"}, {"Pollería", "kg"}, {"Panadería", "unidad"}, {"Peluquería", "sesión"},
                    {"Carnicería", "kg"}, {"Frutería", "kg"}, {"Pescadería", "kg"}, {"Licorería", "unidad"}, {"Spa", "sesión"}};
            Rubro bodega = null;
            for (String[] r : rs) {
                Rubro rubro = rubros.save(new Rubro(r[0], r[1]));
                if (bodega == null) {
                    bodega = rubro;
                }
            }
            parametros.save(parametro("1.1413000", "0.9984000", LocalDate.of(2026, 5, 1), LocalDate.of(2026, 10, 31),
                    "Nota informativa BCRP 07/04/2026"));
            parametros.save(parametro("1.1468000", "1.0314000", LocalDate.of(2026, 11, 1), LocalDate.of(2027, 4, 30),
                    "Actualización BCRP noviembre 2026 – abril 2027"));

            usuarios.save(new Usuario("admin@fiadito.pe", "Administrador Fiadito", encoder.encode(clave), Perfil.ADMIN_PLATAFORMA));
            Usuario admin = usuarios.save(new Usuario("diego@bodegadonlucho.pe", "Diego", encoder.encode(clave), Perfil.ADMIN_NEGOCIO));

            Tienda t = new Tienda();
            t.setRuc("20601234561");
            t.setNombre("Bodega Don Lucho");
            t.setRubro(bodega);
            t.setDireccion("Av. Próceres de la Independencia 1520, San Juan de Lurigancho");
            t.setAdminUsuario(admin);
            t = tiendas.save(t);
            tienda[0] = t;
            ConfigTienda c = new ConfigTienda();
            c.setTienda(t);
            configs.save(c);
            for (String d : List.of("Zárate", "Mangomarca", "Canto Rey")) {
                zonas.save(new ZonaInfluencia(t, d));
            }
            Map<String, Categoria> cat = new HashMap<>();
            for (String k : List.of("Abarrotes", "Bebidas", "Lácteos", "Limpieza", "Bazar")) {
                cat.put(k, categorias.save(new Categoria(t, k)));
            }
            UnidadMedida un = unidades.findByNombreIgnoreCase("unidad").orElseThrow();
            UnidadMedida doc = unidades.findByNombreIgnoreCase("docena").orElseThrow();
            Object[][] cat0 = {
                    {"arroz", "Arroz extra 5 kg", "Costeño", "Abarrotes", "24.50", "25.90", false, un},
                    {"aceite", "Aceite vegetal 1 L", "Primor", "Abarrotes", "11.20", "11.90", false, un},
                    {"fideos", "Fideos spaghetti 1 kg", "Don Vittorio", "Abarrotes", "2.90", "3.10", false, un},
                    {"huevos", "Huevos rosados", "La Calera", "Abarrotes", "7.50", "8.00", false, doc},
                    {"leche", "Leche evaporada 400 g", "Gloria", "Lácteos", "4.30", "4.60", false, un},
                    {"yogurt", "Yogurt de fresa 1 L", "Gloria", "Lácteos", "7.50", "7.95", false, un},
                    {"detergente", "Detergente 2 kg", "Bolívar", "Limpieza", "21.90", "23.50", true, un},
                    {"gaseosa", "Gaseosa 3 L", "Inca Kola", "Bebidas", "12.50", "13.20", false, un},
                    {"cocina", "Cocina 2 hornillas", "Surge", "Bazar", "560.00", "600.00", true, un},
                    {"olla", "Olla arrocera 1.8 L", "Imaco", "Bazar", "119.90", "129.90", true, un},
                    {"gas", "Balón de gas 10 kg", "Solgas", "Bazar", "48.00", "52.00", false, un}};
            for (Object[] o : cat0) {
                Item i = new Item();
                i.setTienda(t);
                i.setTipo(TipoItem.PRODUCTO);
                i.setNombre((String) o[1]);
                i.setMarca((String) o[2]);
                i.setCategoria(cat.get((String) o[3]));
                i.setUnidad((UnidadMedida) o[7]);
                i.setPrecioContado(new BigDecimal((String) o[4]));
                i.setPrecioCredito(new BigDecimal((String) o[5]));
                i.setPermiteCuotas((Boolean) o[6]);
                it.put((String) o[0], items.save(i));
            }
        });

        Usuario admin = usuarios.findByCorreoIgnoreCase("diego@bodegadonlucho.pe").orElseThrow();
        UsuarioAutenticado ua = new UsuarioAutenticado(admin.getId(), admin.getCorreo(), Perfil.ADMIN_NEGOCIO, tienda[0].getId());
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(ua, null, List.of()));

        // Juego 2: TNA 30% con capitalización diaria, moratoria TEA 15%, corte 20 y pago 26
        Long rosa = clienteService.crear(cliente("45781236", "Rosa Quispe Huamán", "987654321", "rosa.quispe@gmail.com",
                "Jr. Los Pinos 245", "Zárate", "NOMINAL", "0.30", "DIARIA", "1000", 6, 20, 26, false)).id();
        // Juego 1: TEA 45%, corte 20 y pago 26, con acceso al portal
        Long carmen = clienteService.crear(cliente("41236587", "Carmen Torres Ríos", "986112450", "carmen.torres@gmail.com",
                "Jr. Las Gardenias 118", "Zárate", "EFECTIVA", "0.45", null, "1500", 6, 20, 26, true)).id();
        Long juan = clienteService.crear(cliente("46598712", "Juan Mamani Ccori", "984321765", null,
                "Calle Los Olivos 330", "Mangomarca", "EFECTIVA", "0.30", null, "500", 3, 20, 26, false)).id();
        Long luis = clienteService.crear(cliente("42587413", "Luis Huamán Paredes", "981234567", null,
                "Av. Canto Grande 870", "Canto Rey", "EFECTIVA", "0.40", null, "300", 3, 10, 15, false)).id();
        clienteService.crear(cliente("47851236", "Pedro Salazar Vega", "980001122", null,
                "Jr. Las Begonias 412", "Zárate", "EFECTIVA", "0.35", null, "600", 3, 20, 26, false));

        tx.executeWithoutResult(s -> {
            Usuario u = usuarios.findByCorreoIgnoreCase("carmen.torres@gmail.com").orElseThrow();
            u.setClaveHash(encoder.encode(clave));
        });

        venta(luis, LocalDateTime.of(2026, 8, 28, 17, 30), "FIN_MES", null,
                linea(it, "olla", 1), linea(it, "gas", 1), linea(it, "aceite", 2), linea(it, "leche", 2));
        venta(rosa, LocalDateTime.of(2026, 9, 3, 9, 15), "FIN_MES", null,
                linea(it, "arroz", 1), linea(it, "aceite", 1), linea(it, "leche", 1), linea(it, "fideos", 1));
        venta(juan, LocalDateTime.of(2026, 9, 5, 11, 0), "FIN_MES", null,
                linea(it, "arroz", 3), linea(it, "leche", 2), linea(it, "detergente", 1), linea(it, "gaseosa", 3));
        venta(carmen, LocalDateTime.of(2026, 9, 8, 16, 40), "FIN_MES", null,
                linea(it, "arroz", 1), linea(it, "aceite", 1), linea(it, "leche", 1), linea(it, "detergente", 2), linea(it, "fideos", 2));
        venta(rosa, LocalDateTime.of(2026, 9, 10, 10, 5), "FIN_MES", null,
                linea(it, "arroz", 2), linea(it, "aceite", 2), linea(it, "detergente", 1), linea(it, "gaseosa", 1),
                linea(it, "leche", 1), linea(it, "fideos", 1));
        venta(carmen, LocalDateTime.of(2026, 9, 15, 10, 24), "CUOTAS", 3, linea(it, "cocina", 1));
        venta(rosa, LocalDateTime.of(2026, 9, 18, 19, 0), "FIN_MES", null, linea(it, "leche", 5), linea(it, "yogurt", 2));
        venta(rosa, LocalDateTime.of(2026, 9, 22, 18, 40), "FIN_MES", null, linea(it, "gas", 1), linea(it, "huevos", 1));

        // El corte de Luis (10/09) ya se generó: así aparece en mora para la demostración
        tx.executeWithoutResult(s -> estadoService.generar(clientes.findById(luis).orElseThrow(), LocalDate.of(2026, 9, 10)));
    }

    private static ParametroGlobal parametro(String pen, String usd, LocalDate desde, LocalDate hasta, String fuente) {
        ParametroGlobal p = new ParametroGlobal();
        p.setTasaMaxPen(new BigDecimal(pen));
        p.setTasaMaxUsd(new BigDecimal(usd));
        p.setFactorMoratoria(new BigDecimal("0.15"));
        p.setVigenciaDesde(desde);
        p.setVigenciaHasta(hasta);
        p.setFuente(fuente);
        return p;
    }

    private static ClienteRequest cliente(String dni, String nombres, String telefono, String correo, String direccion,
                                          String distrito, String tipo, String valor, String capitalizacion, String limite,
                                          int maxMeses, int corte, int pago, boolean acceso) {
        return new ClienteRequest(dni, nombres, telefono, correo, direccion, distrito, true, true, true, tipo,
                new BigDecimal(valor), "ANUAL", capitalizacion, "EFECTIVA", new BigDecimal("0.15"), "ANUAL", null,
                "PEN", new BigDecimal(limite), maxMeses, corte, null, pago, acceso);
    }

    private static ItemVenta linea(Map<String, Item> it, String clave, int cantidad) {
        return new ItemVenta(it.get(clave).getId(), BigDecimal.valueOf(cantidad));
    }

    private void venta(Long idCliente, LocalDateTime fecha, String modalidad, Integer cuotas, ItemVenta... lineas) {
        ventaService.registrar(new VentaRequest(idCliente, new ArrayList<>(List.of(lineas)), modalidad, cuotas, fecha,
                null, null, null, null));
    }
}
