import { Component, OnInit, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../core/auth.service';
import { FechaTrabajoService } from '../core/fecha-trabajo.service';
import { InactividadService } from '../core/inactividad.service';

interface Opcion { ruta: string; icono: string; texto: string; }

const MENUS: Record<string, Opcion[]> = {
  ADMIN_PLATAFORMA: [
    { ruta: '/plataforma/tiendas', icono: '▦', texto: 'Tiendas' },
    { ruta: '/plataforma/rubros', icono: '◧', texto: 'Rubros' },
    { ruta: '/plataforma/tasa-maxima', icono: '%', texto: 'Tasa máxima BCRP' },
    { ruta: '/plataforma/auditoria', icono: '◷', texto: 'Auditoría' }
  ],
  ADMIN_NEGOCIO: [
    { ruta: '/negocio/inicio', icono: '⌂', texto: 'Inicio' },
    { ruta: '/negocio/clientes', icono: '◉', texto: 'Clientes' },
    { ruta: '/negocio/catalogo', icono: '▤', texto: 'Catálogo' },
    { ruta: '/negocio/nueva-venta', icono: '+', texto: 'Nueva venta' },
    { ruta: '/negocio/ventas', icono: '▥', texto: 'Ventas' },
    { ruta: '/negocio/estados-cuenta', icono: '≡', texto: 'Estados de cuenta' },
    { ruta: '/negocio/pagos', icono: '$', texto: 'Pagos' },
    { ruta: '/negocio/configuracion', icono: '⚙', texto: 'Configuración' }
  ],
  CLIENTE: [
    { ruta: '/cliente/mi-deuda', icono: '$', texto: 'Mi deuda' },
    { ruta: '/cliente/mi-cronograma', icono: '≡', texto: 'Mi cronograma' },
    { ruta: '/cliente/historial', icono: '◷', texto: 'Historial' },
    { ruta: '/cliente/mis-datos', icono: '◉', texto: 'Mis datos' }
  ]
};

/** Marco de la app con sesión: menú lateral según el perfil y el contenido de la página. */
@Component({
  selector: 'app-layout',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, FormsModule],
  template: `
    <div class="app">
      <aside class="menu">
        <div class="marca"><span class="logo">F</span> Fiadito</div>
        <div class="menu-sub">{{ subtitulo() }}</div>
        <nav>
          @for (o of opciones(); track o.ruta) {
            <a [routerLink]="o.ruta" routerLinkActive="activo"><span class="ico">{{ o.icono }}</span>{{ o.texto }}</a>
          }
          <a routerLink="/cuenta/clave" routerLinkActive="activo"><span class="ico">🔒</span>Cambiar contraseña</a>
        </nav>
        <div class="menu-pie">
          @if (auth.perfil() === 'ADMIN_NEGOCIO') {
            <label class="fecha-trabajo" title="Para la demostración: calcula la mora y los vencimientos con esta fecha">
              Fecha de trabajo
              <input type="date" [ngModel]="fecha.fecha()" (ngModelChange)="fecha.cambiar($event)" />
              @if (fecha.fecha()) { <button class="link" (click)="fecha.cambiar('')">Usar hoy</button> }
            </label>
          }
          <button class="btn-salir" (click)="salir()">⎋ Cerrar sesión</button>
          <small>Sesión expira por inactividad en {{ inactividad.minutos() }} min</small>
        </div>
      </aside>
      <main class="contenido"><router-outlet /></main>
    </div>
  `
})
export class Layout implements OnInit {
  readonly auth = inject(AuthService);
  readonly fecha = inject(FechaTrabajoService);
  readonly inactividad = inject(InactividadService);

  readonly opciones = computed(() => MENUS[this.auth.perfil() ?? ''] ?? []);
  readonly subtitulo = computed(() => {
    const s = this.auth.sesion();
    if (!s) return '';
    if (s.perfil === 'ADMIN_PLATAFORMA') return 'ADMIN. PLATAFORMA';
    return (s.perfil === 'CLIENTE' ? s.nombre : s.nombreTienda ?? '').toUpperCase();
  });

  ngOnInit(): void {
    this.inactividad.iniciar();
  }

  salir(): void {
    this.inactividad.detener();
    this.auth.logout();
  }
}
