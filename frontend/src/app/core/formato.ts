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

export const PIPES = [SolesPipe, MontoPipe, PctPipe, FechaPipe];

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
