import { Component, OnInit, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { API_URL } from '../../core/config';
import { ResumenPlataforma, TiendaResumen, UsuarioBloqueado } from '../../core/models';
import { PctPipe, FechaPipe } from '../../core/formato';

/** Pantalla 03: tiendas registradas, alta y baja. */
@Component({
  selector: 'app-tiendas',
  imports: [FormsModule, RouterLink, PctPipe, FechaPipe],
  template: `
    <header class="titulo">
      <div><h1>Tiendas registradas</h1><p>Alta y baja de tiendas que operan en Fiadito</p></div>
      <a class="btn" routerLink="/plataforma/tiendas/nueva">+ Nueva tienda</a>
    </header>
    @if (resumen(); as r) {
      <div class="tarjetas">
        <div class="kpi"><span>Tiendas activas</span><b>{{ r.tiendasActivas }}</b><small>de {{ r.tiendasTotal }} registradas</small></div>
        <div class="kpi"><span>Rubros</span><b>{{ r.rubros }}</b><small>bodega, pollería, panadería…</small></div>
        <div class="kpi"><span>Tasa máx. BCRP (soles)</span><b>{{ r.parametroVigente?.tasaMaxPen | pct }}</b>
          <small>vigente {{ r.parametroVigente?.vigenciaDesde | fecha }} – {{ r.parametroVigente?.vigenciaHasta | fecha }}</small></div>
        <div class="kpi"><span>Moratoria máxima</span><b>{{ r.parametroVigente?.moratoriaMaxPen | pct }}</b><small>15% de la compensatoria máx.</small></div>
      </div>
    }
    @if (error()) { <div class="alerta error">{{ error() }}</div> }
    <section class="panel">
      <input class="buscar" placeholder="⌕ Buscar por RUC o nombre" [(ngModel)]="filtro" />
      <table>
        <thead><tr><th>RUC</th><th>Nombre comercial</th><th>Rubro</th><th>Zona de influencia</th><th>Administrador</th><th>Estado</th><th>Acciones</th></tr></thead>
        <tbody>
          @for (t of visibles(); track t.id) {
            <tr>
              <td>{{ t.ruc }}</td><td><b>{{ t.nombre }}</b></td><td>{{ t.rubro }}</td><td>{{ t.zonas.join(', ') }}</td>
              <td>{{ t.adminCorreo }}</td>
              <td><span class="chip" [class.ok]="t.estado === 'ACTIVO'" [class.mal]="t.estado !== 'ACTIVO'">{{ t.estado === 'ACTIVO' ? 'Activa' : 'De baja' }}</span></td>
              <td class="acciones">
                <a [routerLink]="['/plataforma/tiendas', t.id]">Editar</a>
                @if (t.estado === 'ACTIVO') { <button class="link peligro" (click)="cambiar(t, 'BAJA')">Dar de baja</button> }
                @else { <button class="link" (click)="cambiar(t, 'ACTIVO')">Reactivar</button> }
              </td>
            </tr>
          } @empty { <tr><td colspan="7" class="vacio">No hay tiendas registradas.</td></tr> }
        </tbody>
      </table>
      <p class="nota">El administrador de la plataforma no ve los datos personales de los clientes de cada tienda; solo gestiona tiendas, rubros, tasa máxima y auditoría.</p>
    </section>
    @if (bloqueados().length) {
      <section class="panel">
        <h3>Usuarios bloqueados por 5 intentos fallidos</h3>
        <table><tbody>
          @for (u of bloqueados(); track u.id) {
            <tr><td>{{ u.correo }}</td><td>{{ u.nombre }}</td><td>{{ u.perfil }}</td>
              <td><button class="link" (click)="desbloquear(u)">Desbloquear</button></td></tr>
          }
        </tbody></table>
      </section>
    }
  `
})
export class Tiendas implements OnInit {
  private http = inject(HttpClient);
  filtro = '';
  readonly tiendas = signal<TiendaResumen[]>([]);
  readonly resumen = signal<ResumenPlataforma | null>(null);
  readonly bloqueados = signal<UsuarioBloqueado[]>([]);
  readonly error = signal('');

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.http.get<TiendaResumen[]>(`${API_URL}/plataforma/tiendas`).subscribe({ next: (t) => this.tiendas.set(t), error: (e: Error) => this.error.set(e.message) });
    this.http.get<ResumenPlataforma>(`${API_URL}/plataforma/resumen`).subscribe((r) => this.resumen.set(r));
    this.http.get<UsuarioBloqueado[]>(`${API_URL}/plataforma/usuarios-bloqueados`).subscribe((b) => this.bloqueados.set(b));
  }

  visibles(): TiendaResumen[] {
    const f = this.filtro.trim().toLowerCase();
    return this.tiendas().filter((t) => !f || t.ruc.includes(f) || t.nombre.toLowerCase().includes(f));
  }

  cambiar(t: TiendaResumen, estado: string): void {
    const accion = estado === 'BAJA' ? 'dar de baja' : 'reactivar';
    if (!confirm(`¿Seguro que quieres ${accion} ${t.nombre}?`)) return;
    this.http.patch(`${API_URL}/plataforma/tiendas/${t.id}/estado`, { estado }).subscribe({ next: () => this.cargar(), error: (e: Error) => this.error.set(e.message) });
  }

  desbloquear(u: UsuarioBloqueado): void {
    this.http.patch(`${API_URL}/plataforma/usuarios/${u.id}/desbloquear`, {}).subscribe({ next: () => this.cargar(), error: (e: Error) => this.error.set(e.message) });
  }
}
