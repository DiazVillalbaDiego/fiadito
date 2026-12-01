import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { API_URL } from './config';
import { Captcha, LoginPaso1, Sesion } from './models';

const CLAVE = 'fiadito.sesion';

/** Maneja la sesión: login en dos pasos, token guardado y cierre de sesión. */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private router = inject(Router);

  readonly sesion = signal<Sesion | null>(this.leer());
  readonly perfil = computed(() => this.sesion()?.perfil ?? null);

  captcha(): Observable<Captcha> {
    return this.http.get<Captcha>(`${API_URL}/auth/captcha`);
  }

  login(datos: { correo: string; clave: string; captchaToken: string; captchaRespuesta: string }): Observable<LoginPaso1> {
    return this.http.post<LoginPaso1>(`${API_URL}/auth/login`, datos);
  }

  reenviar(correo: string): Observable<LoginPaso1> {
    return this.http.post<LoginPaso1>(`${API_URL}/auth/reenviar`, { correo });
  }

  verificar(correo: string, codigo: string): Observable<Sesion> {
    return this.http.post<Sesion>(`${API_URL}/auth/verificar`, { correo, codigo }).pipe(
      tap((s) => {
        localStorage.setItem(CLAVE, JSON.stringify(s));
        this.sesion.set(s);
      })
    );
  }

  cambiarClave(actual: string, nueva: string): Observable<void> {
    return this.http.post<void>(`${API_URL}/auth/cambiar-clave`, { actual, nueva });
  }

  /** Cierra la sesión en el servidor (para la auditoría) y en el navegador. */
  logout(motivo?: string): void {
    if (this.sesion()) {
      this.http.post(`${API_URL}/auth/logout`, {}).subscribe({ error: () => {} });
    }
    this.limpiar();
    this.router.navigate(['/login'], { queryParams: motivo ? { motivo } : {} });
  }

  limpiar(): void {
    localStorage.removeItem(CLAVE);
    this.sesion.set(null);
  }

  /** Ruta de inicio según el perfil. */
  inicio(): string {
    switch (this.perfil()) {
      case 'ADMIN_PLATAFORMA': return '/plataforma/tiendas';
      case 'ADMIN_NEGOCIO': return '/negocio/inicio';
      case 'CLIENTE': return '/cliente/mi-deuda';
      default: return '/login';
    }
  }

  private leer(): Sesion | null {
    try {
      const texto = localStorage.getItem(CLAVE);
      return texto ? (JSON.parse(texto) as Sesion) : null;
    } catch {
      return null;
    }
  }
}
