import { Component, effect, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { API_URL } from '../../core/config';
import { FechaTrabajoService } from '../../core/fecha-trabajo.service';
import { TableroPagos } from '../../core/models';
import { FechaPipe, SolesPipe } from '../../core/formato';

/** Pantalla 19: cobros pendientes e historial de pagos. */
@Component({
  selector: 'app-pagos',
  imports: [RouterLink, FechaPipe, SolesPipe],
  template: `
    <header class="titulo"><div><h1>Pagos</h1><p>Cobros pendientes e historial de pagos</p></div></header>
    @if (t(); as t) {
      <div class="tarjetas">
        <div class="kpi"><span>Por cobrar</span><b>{{ t.porCobrar | soles }}</b><small>{{ t.clientesPorCobrar }} estados de cuenta</small></div>
        <div class="kpi alerta-kpi"><span>Vencidos</span><b>{{ t.vencido | soles }}</b><small>{{ t.clientesEnMora }} cliente(s) en mora</small></div>
        <div class="kpi"><span>Cobrado en el mes</span><b>{{ t.cobradoMes | soles }}</b><small>{{ t.pagosMes }} pagos</small></div>
      </div>
      <div class="pestanas"><button [class.activo]="pestana() === 1" (click)="pestana.set(1)">Por cobrar</button><button [class.activo]="pestana() === 2" (click)="pestana.set(2)">Historial</button></div>
      <section class="panel">
        @if (pestana() === 1) {
          <table>
            <thead><tr><th>Cliente</th><th>Fecha de pago</th><th>Total</th><th>Situación</th><th></th></tr></thead>
            <tbody>
              @for (p of t.pendientes; track p.idEstadoCuenta) {
                <tr><td><b>{{ p.cliente }}</b></td><td>{{ p.fechaPago | fecha }}</td>
                  <td>{{ p.total | soles }} @if (p.diasMora > 0) { <small>+ mora = {{ p.totalHoy | soles }}</small> }</td>
                  <td>@if (p.diasMora > 0) { <span class="chip mal">{{ p.diasMora }} días de mora</span> } @else { <span class="chip aviso">Vence en {{ p.diasParaVencer }} días</span> }</td>
                  <td><a [routerLink]="['/negocio/pagos/registrar', p.idEstadoCuenta]">Registrar pago ›</a></td></tr>
              } @empty { <tr><td colspan="5" class="vacio">No hay cobros pendientes.</td></tr> }
            </tbody>
          </table>
          <p class="nota">La mora se calcula al registrar el pago con la fecha real (interés compensatorio + intereses moratorios). Solo se acepta el pago total.</p>
        } @else {
          <table>
            <thead><tr><th>Fecha</th><th>Cliente</th><th>Estado de cuenta</th><th>Mora</th><th>Total</th></tr></thead>
            <tbody>
              @for (h of t.historial; track h.id) {
                <tr><td>{{ h.fechaReal | fecha }}</td><td>{{ h.cliente }}</td><td>Corte {{ h.fechaCorte | fecha }}</td><td>{{ h.diasMora }} días</td><td>{{ h.total | soles }}</td></tr>
              } @empty { <tr><td colspan="5" class="vacio">Aún no hay pagos.</td></tr> }
            </tbody>
          </table>
        }
      </section>
    }
  `
})
export class Pagos {
  private http = inject(HttpClient);
  private fecha = inject(FechaTrabajoService);
  readonly t = signal<TableroPagos | null>(null);
  readonly pestana = signal(1);

  constructor() {
    effect(() => {
      this.fecha.fecha();
      this.http.get<TableroPagos>(`${API_URL}/negocio/pagos`, { params: this.fecha.params() }).subscribe((t) => this.t.set(t));
    });
  }
}
