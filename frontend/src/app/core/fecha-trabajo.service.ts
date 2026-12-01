import { Injectable, signal } from '@angular/core';
import { HttpParams } from '@angular/common/http';

const CLAVE = 'fiadito.fechaTrabajo';

/**
 * Fecha con la que se calculan la mora y los vencimientos. Vacía = hoy.
 * Sirve para la demostración con los juegos de prueba (setiembre 2026).
 */
@Injectable({ providedIn: 'root' })
export class FechaTrabajoService {
  readonly fecha = signal<string>(localStorage.getItem(CLAVE) ?? '');

  cambiar(valor: string): void {
    this.fecha.set(valor);
    if (valor) {
      localStorage.setItem(CLAVE, valor);
    } else {
      localStorage.removeItem(CLAVE);
    }
  }

  /** Fecha efectiva en formato yyyy-MM-dd. */
  hoy(): string {
    return this.fecha() || hoyLocal();
  }

  params(): HttpParams {
    return this.fecha() ? new HttpParams().set('hoy', this.fecha()) : new HttpParams();
  }
}

export function hoyLocal(): string {
  const d = new Date();
  const mm = String(d.getMonth() + 1).padStart(2, '0');
  const dd = String(d.getDate()).padStart(2, '0');
  return `${d.getFullYear()}-${mm}-${dd}`;
}
