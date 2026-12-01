import { Injectable, inject, signal } from '@angular/core';
import { AuthService } from './auth.service';

/** Cierra la sesión después de 15 minutos sin actividad (mouse, teclado o toque). */
@Injectable({ providedIn: 'root' })
export class InactividadService {
  private auth = inject(AuthService);
  private temporizador: ReturnType<typeof setTimeout> | null = null;
  private iniciado = false;
  readonly minutos = signal(15);

  iniciar(): void {
    const s = this.auth.sesion();
    if (!s || this.iniciado) {
      return;
    }
    this.iniciado = true;
    this.minutos.set(s.minutosInactividad || 15);
    const reiniciar = () => this.reiniciar();
    ['mousemove', 'keydown', 'click', 'touchstart', 'scroll'].forEach((e) =>
      window.addEventListener(e, reiniciar, { passive: true })
    );
    this.reiniciar();
  }

  detener(): void {
    if (this.temporizador) {
      clearTimeout(this.temporizador);
    }
    this.iniciado = false;
  }

  private reiniciar(): void {
    if (this.temporizador) {
      clearTimeout(this.temporizador);
    }
    this.temporizador = setTimeout(() => {
      this.detener();
      this.auth.logout('inactividad');
    }, this.minutos() * 60_000);
  }
}
