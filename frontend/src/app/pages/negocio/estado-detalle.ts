import { Component, effect, inject, input, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { API_URL } from '../../core/config';
import { EstadoDetalle } from '../../core/models';
import { FechaPipe, MontoPipe, PctPipe, SolesPipe } from '../../core/formato';

/** Pantalla 18: listado de pago de un cliente con las compras ordenadas por fecha y sus intereses. */
@Component({
  selector: 'app-estado-detalle',
  imports: [RouterLink, FechaPipe, MontoPipe, PctPipe, SolesPipe],
  template: `
    @if (e(); as e) {
      <header class="titulo">
        <div><h1>Estado de cuenta · {{ e.cliente }}</h1>
          <p>Corte: {{ e.fechaCorte | fecha }} {{ e.horaCorte.substring(0, 5) }} · Pago: {{ e.fechaPago | fecha }} · {{ e.tasaTexto }} ({{ e.teaTexto }})</p></div>
        <div class="botones no-imprimir">
          <button class="btn sec" (click)="imprimir()">Exportar PDF</button>
          @if (e.estado === 'PENDIENTE') { <a class="btn" [routerLink]="['/negocio/pagos/registrar', e.id]">Registrar pago</a> }
        </div>
      </header>
      <div class="tarjetas">
        <div class="kpi"><span>Capital del ciclo</span><b>{{ e.capital | soles: e.moneda }}</b></div>
        <div class="kpi"><span>Interés compensatorio</span><b>{{ e.interes | soles: e.moneda }}</b></div>
        <div class="kpi"><span>Total a pagar el {{ e.fechaPago | fecha }}</span><b>{{ e.total | soles: e.moneda }}</b></div>
        <div class="kpi"><span>Cuotas del mes</span><b>{{ e.totalCuotas | soles: e.moneda }}</b><small>{{ e.cuotas.length ? e.cuotas.length + ' cuota(s) incluidas' : 'sin compras en cuotas vencidas' }}</small></div>
      </div>
      <section class="panel">
        <h3>Compras del ciclo (ordenadas por fecha)</h3>
        <table>
          <thead><tr><th>Fecha</th><th>Descripción</th><th>Modalidad</th><th>Monto</th><th>Días hasta pago</th><th>Interés</th><th>Subtotal</th></tr></thead>
          <tbody>
            @for (c of e.compras; track c.idVenta) {
              <tr><td>{{ c.fechaHora | fecha }}</td><td>Compra #{{ c.idVenta }} · {{ c.descripcion }}</td><td>Fin de mes</td><td>{{ c.monto | monto }}</td>
                <td>{{ c.dias }}</td><td>{{ c.interes | monto }}</td><td>{{ c.subtotal | monto }}</td></tr>
            }
            @for (q of e.cuotas; track q.idVenta + '-' + q.numero) {
              <tr><td>{{ q.fechaVenc | fecha }}</td><td>Cuota {{ q.numero }} de {{ q.de }} · {{ q.descripcion }}</td><td>Cuotas</td><td>{{ q.amortizacion | monto }}</td>
                <td>—</td><td>{{ q.interes | monto }}</td><td>{{ q.monto | monto }}</td></tr>
            }
          </tbody>
          <tfoot><tr><td colspan="3"><b>Total del ciclo</b></td><td><b>{{ e.capital | monto }}</b></td><td></td><td><b>{{ e.interes | monto }}</b></td><td><b>{{ e.total | monto }}</b></td></tr></tfoot>
        </table>
        @for (s of e.siguienteCiclo; track s.idVenta) {
          <p class="nota">La compra del {{ s.fechaHora | fecha }} ({{ s.monto | soles: e.moneda }}) se hizo después del corte, así que pasa al siguiente estado de cuenta.</p>
        }
        @if (e.pago; as p) {
          <h3>Pago registrado</h3>
          <table><tbody>
            <tr><td>Fecha de pago</td><td>{{ p.fechaReal | fecha }} ({{ p.diasMora }} días de mora)</td></tr>
            @if (p.diasMora > 0) {
              <tr><td>Interés compensatorio en mora</td><td>{{ p.intCompMora | monto }}</td></tr>
              <tr><td><b>Intereses por mora</b> ({{ e.tasaMorTexto }})</td><td>{{ p.intMoratorio | monto }}</td></tr>
            }
            <tr><td><b>Total pagado</b></td><td><b>{{ p.total | soles: e.moneda }}</b></td></tr>
            <tr><td>Imputación</td><td>1) Mora {{ p.imputadoMora | monto }} → 2) Interés {{ p.imputadoInteres | monto }} → 3) Capital {{ p.imputadoCapital | monto }}</td></tr>
            @if (p.tcea !== null) { <tr><td>TCEA efectiva del ciclo</td><td>{{ p.tcea | pct }}</td></tr> }
          </tbody></table>
        } @else {
          <p class="nota">Si el pago se hace después del {{ e.fechaPago | fecha }}, se agrega un ítem aparte «Intereses por mora».</p>
        }
      </section>
    } @else if (error()) { <div class="alerta error">{{ error() }}</div> }
  `
})
export class EstadoDetallePage {
  private http = inject(HttpClient);
  readonly id = input.required<string>();
  readonly e = signal<EstadoDetalle | null>(null);
  readonly error = signal('');

  constructor() {
    effect(() => {
      this.http.get<EstadoDetalle>(`${API_URL}/negocio/estados-cuenta/${this.id()}`).subscribe({ next: (e) => this.e.set(e), error: (x: Error) => this.error.set(x.message) });
    });
  }

  imprimir(): void {
    window.print();
  }
}
