import { Component, computed, effect, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { API_URL } from '../../core/config';
import { FechaTrabajoService } from '../../core/fecha-trabajo.service';
import { EstadoResumen, TableroEstados } from '../../core/models';
import { FechaPipe, MontoPipe, SolesPipe, textoSituacion } from '../../core/formato';
import { Ayuda } from '../../shared/ayuda';

/** Pantalla 17: estados de cuenta generados en cada fecha de corte. */
@Component({
  selector: 'app-estados-cuenta',
  imports: [FormsModule, RouterLink, FechaPipe, MontoPipe, SolesPipe, Ayuda],
  template: `
    <header class="titulo"><div><h1>Estados de cuenta</h1><p>Se generan solos en la fecha y hora de corte de cada cliente</p></div></header>
    @if (t(); as t) {
      <div class="tarjetas">
        <div class="kpi"><span>Estados generados</span><b>{{ t.generados }}</b></div>
        <div class="kpi"><span>Total por cobrar</span><b>{{ t.porCobrar | soles }}</b><small>{{ t.pendientes }} pendientes</small></div>
        <div class="kpi"><span>Pagados</span><b>{{ t.pagados }}</b><small>{{ t.totalPagado | soles }}</small></div>
        <div class="kpi alerta-kpi"><span>Vencidos</span><b>{{ t.vencidos }}</b><small>{{ t.totalVencido | soles }}</small></div>
      </div>
    }
    <section class="panel">
      <div class="fila">
        @for (f of filtros; track f.valor) { <button class="chip" [class.activo]="filtro() === f.valor" (click)="filtro.set(f.valor)">{{ f.texto }}</button> }
        <span class="separador"></span>
        <label>Generar corte del <app-ayuda texto="La tarea diaria lo hace sola a las 00:10; este botón es para hacerlo a mano (por ejemplo en la demostración)." />
          <input type="date" [(ngModel)]="fechaCorte" /></label>
        <button class="btn sec" (click)="generar()">Generar ahora</button>
      </div>
      @if (mensaje()) { <div class="alerta ok">{{ mensaje() }}</div> }
      @if (error()) { <div class="alerta error">{{ error() }}</div> }
      <table>
        <thead><tr><th>Cliente</th><th>Corte</th><th>Pago</th><th>Compras</th><th>Interés</th><th>Total</th><th>Estado</th><th></th></tr></thead>
        <tbody>
          @for (e of visibles(); track e.id) {
            <tr><td><b>{{ e.cliente }}</b></td><td>{{ e.fechaCorte | fecha }}</td><td>{{ e.fechaPago | fecha }}</td><td>{{ e.capital | monto }}</td>
              <td>{{ e.interes | monto }}</td><td><b>{{ e.total | monto }}</b></td>
              <td><span class="chip" [class.ok]="e.situacion === 'PAGADO'" [class.mal]="e.situacion === 'VENCIDO'" [class.aviso]="e.situacion === 'PENDIENTE'">{{ texto(e) }}</span></td>
              <td><a [routerLink]="['/negocio/estados-cuenta', e.id]">Ver detalle ›</a></td></tr>
          } @empty { <tr><td colspan="8" class="vacio">No hay estados de cuenta con ese filtro.</td></tr> }
        </tbody>
      </table>
    </section>
  `
})
export class EstadosCuenta {
  private http = inject(HttpClient);
  private fecha = inject(FechaTrabajoService);
  readonly t = signal<TableroEstados | null>(null);
  readonly filtro = signal('');
  readonly mensaje = signal('');
  readonly error = signal('');
  fechaCorte = '';
  readonly filtros = [{ valor: '', texto: 'Todos' }, { valor: 'PENDIENTE', texto: 'Pendientes' }, { valor: 'PAGADO', texto: 'Pagados' }, { valor: 'VENCIDO', texto: 'Vencidos' }];
  readonly visibles = computed(() => (this.t()?.estados ?? []).filter((e) => !this.filtro() || e.situacion === this.filtro()));

  constructor() {
    effect(() => {
      this.fecha.fecha();
      this.fechaCorte = this.fecha.hoy();
      this.cargar();
    });
  }

  cargar(): void {
    this.http.get<TableroEstados>(`${API_URL}/negocio/estados-cuenta`, { params: this.fecha.params() }).subscribe((t) => this.t.set(t));
  }

  texto(e: EstadoResumen): string {
    return textoSituacion(e.situacion, e.diasMora);
  }

  generar(): void {
    this.error.set('');
    this.mensaje.set('');
    this.http.post<EstadoResumen[]>(`${API_URL}/negocio/estados-cuenta/generar`, { fechaCorte: this.fechaCorte }).subscribe({
      next: (g) => { this.mensaje.set(g.length ? `Se generaron ${g.length} estado(s) de cuenta.` : 'No había compras ni cuotas para cobrar en ese corte (o ya estaban generados).'); this.cargar(); },
      error: (e: Error) => this.error.set(e.message)
    });
  }
}
