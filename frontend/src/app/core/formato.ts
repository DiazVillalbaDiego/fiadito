import { Pipe, PipeTransform } from '@angular/core';

const numero = (v: number, dec: number) =>
  Number(v).toLocaleString('es-PE', { minimumFractionDigits: dec, maximumFractionDigits: dec });

/** Monto con su moneda: 1234.5 → "S/ 1,234.50". */
@Pipe({ name: 'soles' })
export class SolesPipe implements PipeTransform {
  transform(v: number | null | undefined, moneda = 'PEN'): string {
    if (v === null || v === undefined) {
      return '—';
    }
    return `${moneda === 'USD' ? 'US$' : 'S/'} ${numero(v, 2)}`;
  }
}

/** Número con 2 decimales sin símbolo. */
@Pipe({ name: 'monto' })
export class MontoPipe implements PipeTransform {
  transform(v: number | null | undefined): string {
    return v === null || v === undefined ? '—' : numero(v, 2);
  }
}

/** Proporción a porcentaje: 0.45 → "45.00%". */
@Pipe({ name: 'pct' })
export class PctPipe implements PipeTransform {
  transform(v: number | null | undefined, dec = 2): string {
    return v === null || v === undefined ? '—' : `${numero(v * 100, dec)}%`;
  }
}

/** Fecha "2026-09-26" o "2026-09-26T10:24:00" → "26/09/2026" (sin cambio de zona horaria). */
@Pipe({ name: 'fecha' })
export class FechaPipe implements PipeTransform {
  transform(v: string | null | undefined, conHora = false): string {
    if (!v) {
      return '—';
    }
    const [f, h] = v.split('T');
    const [y, m, d] = f.split('-');
    const texto = `${d}/${m}/${y}`;
    return conHora && h ? `${texto} ${h.substring(0, 5)}` : texto;
  }
}

/** DNI oculto para que no se lea en pantalla: "12345678" → "••••5678". */
@Pipe({ name: 'dniOculto' })
export class DniOcultoPipe implements PipeTransform {
  transform(v: string | null | undefined): string {
    return v ? `••••${v.slice(-4)}` : '—';
  }
}

export const PIPES = [SolesPipe, MontoPipe, PctPipe, FechaPipe, DniOcultoPipe];

/** Opciones de periodos de tasa (año comercial de 360 días). */
export const PERIODOS = [
  { valor: 'DIARIA', texto: 'Diaria (1 d)' },
  { valor: 'QUINCENAL', texto: 'Quincenal (15 d)' },
  { valor: 'MENSUAL', texto: 'Mensual (30 d)' },
  { valor: 'BIMESTRAL', texto: 'Bimestral (60 d)' },
  { valor: 'TRIMESTRAL', texto: 'Trimestral (90 d)' },
  { valor: 'CUATRIMESTRAL', texto: 'Cuatrimestral (120 d)' },
  { valor: 'SEMESTRAL', texto: 'Semestral (180 d)' },
  { valor: 'ANUAL', texto: 'Anual (360 d)' }
];

const DIAS: Record<string, number> = { DIARIA: 1, QUINCENAL: 15, MENSUAL: 30, BIMESTRAL: 60, TRIMESTRAL: 90, CUATRIMESTRAL: 120, SEMESTRAL: 180, ANUAL: 360 };

/** Convierte una tasa (valor en %) a TEA con la misma fórmula del backend, solo para avisar en pantalla. */
export function teaDe(tipo: string, valorPct: number | null, periodo: string, cap: string | null): number | null {
  if (!valorPct || valorPct <= 0) return null;
  const v = valorPct / 100;
  if (tipo === 'NOMINAL') {
    if (!cap) return null;
    const m = DIAS[periodo] / DIAS[cap];
    const n = 360 / DIAS[cap];
    return Math.pow(1 + v / m, n) - 1;
  }
  return Math.pow(1 + v, 360 / DIAS[periodo]) - 1;
}

/** Texto del estado de una venta. */
export function textoEstadoVenta(estado: string | null): string {
  switch (estado) {
    case 'PENDIENTE': return 'Pendiente';
    case 'EN_ESTADO': return 'En estado de cuenta';
    case 'PAGADA': return 'Pagada';
    default: return estado ?? '—';
  }
}

/** Texto de cómo queda la deuda después de un pago anticipado. */
export function textoEfecto(efecto: string): string {
  switch (efecto) {
    case 'REDUCIR_CUOTA': return 'Baja el monto de la cuota';
    case 'REDUCIR_PLAZO': return 'Baja el número de cuotas';
    case 'REDUCIR_SALDO': return 'Baja la deuda';
    case 'CANCELACION': return 'Deuda cancelada';
    default: return efecto;
  }
}

/** Texto de la situación de un cliente o estado de cuenta. */
export function textoSituacion(codigo: string, dias = 0): string {
  switch (codigo) {
    case 'EN_MORA': case 'VENCIDO': return `En mora · ${dias} d`;
    case 'POR_VENCER': return 'Por vencer';
    case 'AL_DIA': return 'Al día';
    case 'SIN_DEUDA': return 'Sin deuda';
    case 'PAGADO': return 'Pagado';
    case 'PENDIENTE': return 'Pendiente';
    default: return codigo;
  }
}
