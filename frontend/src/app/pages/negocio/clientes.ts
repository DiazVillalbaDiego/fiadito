import { Component, computed, effect, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { API_URL } from '../../core/config';
import { FechaTrabajoService } from '../../core/fecha-trabajo.service';
import { ClienteResumen } from '../../core/models';
import { FechaPipe, MontoPipe, SolesPipe, textoSituacion } from '../../core/formato';
import { Dni } from '../../shared/dni';

/** Pantalla 12: clientes de la tienda con su deuda, uso del crédito y situación. */
@Component({
  selector: 'app-clientes',
  imports: [FormsModule, RouterLink, FechaPipe, MontoPipe, SolesPipe, Dni],
  template: `
    <header class="titulo">
      <div><h1>Clientes</h1><p>{{ lista().length }} clientes registrados</p></div>
      <a class="btn" routerLink="/negocio/clientes/nuevo">+ Registrar cliente</a>
    </header>
    <div class="tarjetas">
      <div class="kpi"><span>Al día</span><b>{{ cuenta('AL_DIA') + cuenta('SIN_DEUDA') }}</b><small>sin deuda vencida</small></div>
      <div class="kpi"><span>Por vencer (7 días)</span><b>{{ cuenta('POR_VENCER') }}</b><small>{{ porVencer() | soles }} por cobrar</small></div>
      <div class="kpi alerta-kpi"><span>En mora</span><b>{{ cuenta('EN_MORA') }}</b></div>
      <div class="kpi"><span>Crédito usado</span><b>{{ usoTotal() }}%</b><small>de {{ limiteTotal() | soles }} otorgados</small></div>
    </div>
    <section class="panel">
      <div class="fila">
        <input class="buscar" placeholder="⌕ Buscar por nombre o DNI" [(ngModel)]="texto" />
        @for (f of filtros; track f.valor) { <button class="chip" [class.activo]="filtro() === f.valor" (click)="filtro.set(f.valor)">{{ f.texto }}</button> }
      </div>
      <table>
        <thead><tr><th>Cliente</th><th>DNI</th><th>Límite</th><th>Deuda</th><th>Crédito usado</th><th>Próximo pago</th><th>Estado</th><th></th></tr></thead>
        <tbody>
          @for (c of visibles(); track c.id) {
            <tr [class.baja]="c.estado !== 'ACTIVO'">
              <td><b>{{ c.nombres }}</b></td><td><app-dni [dni]="c.dni" /></td><td>{{ c.limite | monto }}</td><td>{{ c.deuda | monto }}</td>
              <td><div class="barra"><span [style.width.%]="c.usoPct"></span></div>{{ c.usoPct }}%</td>
              <td>@if (c.proximoPago) { {{ c.proximoPago | fecha }} · {{ c.proximoTotal | soles }} } @else { — }</td>
              <td><span class="chip" [class.mal]="c.situacion === 'EN_MORA'" [class.aviso]="c.situacion === 'POR_VENCER'" [class.ok]="c.situacion === 'AL_DIA' || c.situacion === 'SIN_DEUDA'">{{ situacion(c) }}</span></td>
              <td><a [routerLink]="['/negocio/clientes', c.id]">Ver ›</a></td>
            </tr>
          } @empty { <tr><td colspan="8" class="vacio">No hay clientes con ese filtro.</td></tr> }
        </tbody>
      </table>
    </section>
  `
})
export class Clientes {
  private http = inject(HttpClient);
  private fecha = inject(FechaTrabajoService);
  readonly lista = signal<ClienteResumen[]>([]);
  readonly filtro = signal('');
  texto = '';
  readonly filtros = [{ valor: '', texto: 'Todos' }, { valor: 'AL_DIA', texto: 'Al día' }, { valor: 'POR_VENCER', texto: 'Por vencer' }, { valor: 'EN_MORA', texto: 'En mora' }];
  readonly limiteTotal = computed(() => this.lista().filter((c) => c.estado === 'ACTIVO').reduce((s, c) => s + c.limite, 0));
  readonly usoTotal = computed(() => {
    const l = this.limiteTotal();
    return l ? Math.round((this.lista().reduce((s, c) => s + c.deuda, 0) * 100) / l) : 0;
  });
  readonly porVencer = computed(() => this.lista().filter((c) => c.situacion === 'POR_VENCER').reduce((s, c) => s + (c.proximoTotal ?? 0), 0));

  constructor() {
    effect(() => {
      this.fecha.fecha();
      this.http.get<ClienteResumen[]>(`${API_URL}/negocio/clientes`, { params: this.fecha.params() }).subscribe((l) => this.lista.set(l));
    });
  }

  cuenta(s: string): number {
    return this.lista().filter((c) => c.situacion === s).length;
  }

  visibles(): ClienteResumen[] {
    const t = this.texto.trim().toLowerCase();
    return this.lista().filter((c) =>
      (!this.filtro() || c.situacion === this.filtro() || (this.filtro() === 'AL_DIA' && c.situacion === 'SIN_DEUDA')) &&
      (!t || c.nombres.toLowerCase().includes(t) || c.dni.includes(t)));
  }

  situacion(c: ClienteResumen): string {
    return c.estado !== 'ACTIVO' ? 'De baja' : textoSituacion(c.situacion, c.diasMora);
  }
}
