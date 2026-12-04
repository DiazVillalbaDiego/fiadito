/** Tipos de datos que devuelve la API de Fiadito. */

export type Perfil = 'ADMIN_PLATAFORMA' | 'ADMIN_NEGOCIO' | 'CLIENTE';

export interface Sesion {
  token: string; perfil: Perfil; nombre: string; correo: string;
  idTienda: number | null; nombreTienda: string | null; minutosInactividad: number;
}
export interface Captcha { token: string; pregunta: string; }
export interface LoginPaso1 { correo: string; correoEnmascarado: string; minutos: number; codigoDev: string | null; }
export interface Opcion { id: number; nombre: string; }
export interface Pagina<T> { contenido: T[]; pagina: number; totalPaginas: number; total: number; }

export interface Parametro {
  id: number; tasaMaxPen: number; tasaMaxUsd: number; factorMoratoria: number;
  moratoriaMaxPen: number; moratoriaMaxUsd: number; vigenciaDesde: string; vigenciaHasta: string;
  fuente: string | null; vigente: boolean;
}
export interface TiendaResumen {
  id: number; ruc: string; nombre: string; idRubro: number; rubro: string; direccion: string;
  zonas: string[]; adminNombre: string; adminCorreo: string; estado: string;
}
export interface RubroResumen { id: number; nombre: string; unidadSugerida: string | null; tiendas: number; estado: string; }
export interface AuditoriaFila {
  id: number; fechaHora: string; usuario: string; operacion: string; tabla: string; idRegistro: number | null;
  ip: string | null; valorAnterior: string | null; valorNuevo: string | null;
}
export interface UsuarioBloqueado { id: number; correo: string; nombre: string; perfil: string; }
export interface ResumenPlataforma { tiendasActivas: number; tiendasTotal: number; rubros: number; parametroVigente: Parametro | null; }

export interface ConfigTienda {
  idTienda: number; nombre: string; ruc: string; rubro: string; direccion: string; tipoItems: string;
  controlaStock: boolean; monedaDef: string; tasaDef: number | null; diaCorteDef: number; horaCorteDef: string;
  diaPagoDef: number; zonas: Opcion[]; categorias: Opcion[]; unidades: Opcion[];
}
export interface Item {
  id: number; tipo: string; nombre: string; marca: string | null; proveedor: string | null; descripcion: string | null;
  idCategoria: number; categoria: string; idUnidad: number; unidad: string; imagen: string | null;
  precioContado: number; precioCredito: number; permiteCuotas: boolean; stock: number | null; estado: string;
}

export interface ClienteResumen {
  id: number; nombres: string; dni: string; moneda: string; limite: number; deuda: number; usoPct: number;
  proximoPago: string | null; proximoTotal: number | null; situacion: string; diasMora: number; estado: string;
}
export interface Condicion {
  tipoTasa: string; valorTasa: number; periodoTasa: string; capitalizacion: string | null;
  tipoTasaMor: string; valorTasaMor: number; periodoTasaMor: string; capitalizacionMor: string | null;
  moneda: string; limiteCredito: number; maxMeses: number; diaCorte: number; horaCorte: string; diaPago: number;
  tasaTexto: string; teaTexto: string; tasaMorTexto: string;
}
export interface Consentimiento { tratamiento: string | null; confidencialidad: string | null; almacenamiento: string | null; }
export interface ClienteDetalle {
  id: number; dni: string; nombres: string; telefono: string | null; correo: string | null; direccion: string;
  distrito: string; aceptaPolitica: boolean; fechaConsentimiento: string; consentimiento: Consentimiento;
  estado: string; tieneAcceso: boolean;
  condicion: Condicion; deuda: number; disponible: number; proximoPago: string | null; proximoTotal: number | null;
  situacion: string; diasMora: number;
  compras: VentaFila[];
  estados: { id: number; fechaCorte: string; fechaPago: string; total: number; estado: string }[];
  pagos: { id: number; fechaReal: string; fechaCorte: string; diasMora: number; total: number }[];
}
export interface ClienteGuardado { id: number; accesoCorreo: string | null; claveTemporal: string | null; }

export interface FilaCronograma {
  numero: number; fecha: string; saldoInicial: number; interes: number; amortizacion: number;
  cuota: number; saldoFinal: number; estado: string;
}
export interface LineaVenta {
  idItem: number; nombre: string; unidad: string; cantidad: number; precioUnitario: number; subtotal: number; permiteCuotas: boolean;
}
export interface VentaVista {
  id: number | null; idCliente: number; cliente: string; moneda: string; fechaHora: string; lineas: LineaVenta[];
  monto: number; limite: number; deudaActual: number | null; disponible: number | null; disponibleDespues: number | null;
  modalidad: string; nCuotas: number; maxMeses: number; todosPermitenCuotas: boolean; fechaCorte: string; horaCorte: string;
  fechaPago: string; despuesDelCorte: boolean; tasaTexto: string; ted: number; tem: number; teaTexto: string;
  tasaEspecial: boolean; tasa: TasaVenta | null; condiciones: CondicionesVenta;
  diasHastaPago: number | null; interesEstimado: number | null; totalEstimado: number | null;
  diasGracia: number | null; capitalGracia: number | null; cuota: number | null; tcea: number | null;
  cronograma: FilaCronograma[]; capitalPendiente: number; totalPrepagado: number; prepagos: PrepagoFila[];
  estado: string | null;
}
export interface TasaVenta { tipoTasa: string; valorTasa: number; periodoTasa: string; capitalizacion: string | null; }
export interface CondicionesVenta {
  tasaPactadaTexto: string; teaPactadaTexto: string; tasaMorTexto: string; diaCorte: number; diaPago: number; topeTea: number | null;
}
export interface ItemComprado { nombre: string; cantidad: number; unidad: string; precioUnitario: number; subtotal: number; }
export interface VentaFila {
  id: number; fechaHora: string; idCliente: number; cliente: string; descripcion: string; items: ItemComprado[];
  modalidad: string; nCuotas: number; cuotasPagadas: number; monto: number; tasaTexto: string; teaTexto: string;
  tasaEspecial: boolean; cuota: number | null; interes: number; total: number; prepagado: number; porPagar: number;
  fechaCorte: string; fechaPago: string; estado: string;
}
export interface PrepagoFila {
  id: number; fechaReal: string; monto: number; interes: number; capital: number; saldoDespues: number; efecto: string;
  cuotasAntes: number | null; cuotasDespues: number | null; cuotaAntes: number | null; cuotaDespues: number | null;
}
export interface PrepagoVista {
  idVenta: number; modalidad: string; moneda: string; fechaReal: string; dias: number; capitalBase: number; interes: number;
  deuda: number; monto: number; capital: number; saldoDespues: number; efecto: string;
  cuotasAntes: number | null; cuotasDespues: number | null; cuotaAntes: number | null; cuotaDespues: number | null;
  ahorro: number; cronograma: FilaCronograma[]; idPrepago: number | null;
}

export interface EstadoResumen {
  id: number; idCliente: number; cliente: string; fechaCorte: string; fechaPago: string; capital: number;
  interes: number; total: number; estado: string; situacion: string; diasMora: number;
}
export interface TableroEstados {
  generados: number; porCobrar: number; pendientes: number; pagados: number; totalPagado: number;
  vencidos: number; totalVencido: number; estados: EstadoResumen[];
}
export interface CompraEstado { idVenta: number; fechaHora: string; descripcion: string; monto: number; dias: number; interes: number | null; subtotal: number; }
export interface CuotaEstado { idVenta: number; descripcion: string; numero: number; de: number; fechaVenc: string; interes: number; amortizacion: number; monto: number; }
export interface PagoEstado {
  id: number; fechaReal: string; diasMora: number; intCompMora: number; intMoratorio: number; total: number;
  imputadoMora: number; imputadoInteres: number; imputadoCapital: number; tcea: number | null;
}
export interface EstadoDetalle {
  id: number; idCliente: number; cliente: string; moneda: string; fechaCorte: string; horaCorte: string; fechaPago: string;
  tasaTexto: string; teaTexto: string; tasaMorTexto: string; capital: number; interes: number; total: number;
  totalCuotas: number; estado: string; compras: CompraEstado[]; cuotas: CuotaEstado[]; siguienteCiclo: CompraEstado[];
  pago: PagoEstado | null;
}

export interface PagoVista {
  idEstadoCuenta: number; cliente: string; fechaCorte: string; fechaPago: string; fechaReal: string;
  tasaTexto: string; tasaMorTexto: string; capital: number; interesCiclo: number; deuda: number; diasMora: number;
  intCompMora: number; intMoratorio: number; total: number; imputadoMora: number; imputadoInteres: number;
  imputadoCapital: number; tcea: number | null; idPago: number | null;
}
export interface PorCobrar {
  idEstadoCuenta: number; idCliente: number; cliente: string; fechaPago: string; total: number;
  totalHoy: number; diasMora: number; diasParaVencer: number;
}
export interface PagoHistorial { id: number; fechaReal: string; cliente: string; fechaCorte: string; diasMora: number; total: number; }
export interface TableroPagos {
  porCobrar: number; clientesPorCobrar: number; vencido: number; clientesEnMora: number; cobradoMes: number;
  pagosMes: number; pendientes: PorCobrar[]; historial: PagoHistorial[];
}
export interface Inicio {
  hoy: string; totalFiado: number; clientesConDeuda: number; limiteOtorgado: number; usoCartera: number;
  porCobrar: number; estadosPorCobrar: number; enMora: number; clientesEnMora: number; maxDiasMora: number;
  morosidad: number; ventasMes: number; nVentasMes: number; interesesCobrados: number; teaPromedio: number;
  proximos: PorCobrar[]; enMoraLista: PorCobrar[];
}
export interface MiDeuda {
  tienda: string; moneda: string; limite: number; deuda: number; disponible: number; tasaMorTexto: string;
  estadoPendiente: EstadoDetalle | null; situacion: string; diasMora: number;
  proximaCuota: { idVenta: number; descripcion: string; numero: number; de: number; fechaVenc: string; monto: number } | null;
  comprasDelCiclo: { idVenta: number; fechaHora: string; descripcion: string; monto: number; fechaPago: string; interesAlPago: number }[];
}
export interface Movimiento { fecha: string; tipo: string; descripcion: string; modalidad: string | null; monto: number; estado: string; }
