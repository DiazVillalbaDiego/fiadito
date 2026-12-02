import { Component, effect, inject, input, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { API_URL } from '../../core/config';
import { VentaVista } from '../../core/models';
import { FechaPipe, MontoPipe, PctPipe, SolesPipe } from '../../core/formato';

/** Detalle de una venta registrada (ítems, ciclo y cronograma si es en cuotas). */
@Component({
  selector: 'app-venta-detalle',
  imports: [RouterLink, FechaPipe, MontoPipe, PctPipe, SolesPipe],
  template: `
    @if (v(); as v) {
      <header class="titulo"><div><h1>Venta #{{ v.id }}</h1>
        <p><a [routerLink]="['/negocio/clientes', v.idCliente]">{{ v.cliente }}</a> · {{ v.fechaHora | fecha: true }} · {{ v.modalidad === 'CUOTAS' ? v.nCuotas + ' cuotas' : 'Fin de mes' }} · {{ v.estado }}</p></div></header>
      <div class="dos-columnas ancho">
        <section class="panel">
          <h3>Ítems</h3>
          <table><thead><tr><th>Ítem</th><th>Cant.</th><th>Precio crédito</th><th>Subtotal</th></tr></thead><tbody>
            @for (l of v.lineas; track l.idItem) { <tr><td>{{ l.nombre }}</td><td>{{ l.cantidad }} {{ l.unidad }}</td><td>{{ l.precioUnitario | monto }}</td><td>{{ l.subtotal | monto }}</td></tr> }
          </tbody><tfoot><tr><td colspan="3"><b>Total</b></td><td><b>{{ v.monto | soles: v.moneda }}</b></td></tr></tfoot></table>
          <p>Ciclo: corte {{ v.fechaCorte | fecha }} · pago {{ v.fechaPago | fecha }} · {{ v.tasaTexto }} ({{ v.teaTexto }})</p>
          @if (v.modalidad === 'FIN_MES') { <p>Interés al {{ v.fechaPago | fecha }} ({{ v.diasHastaPago }} días): <b>{{ v.interesEstimado | soles: v.moneda }}</b></p> }
        </section>
        @if (v.modalidad === 'CUOTAS') {
          <section class="panel">
            <h3>Cronograma (método francés)</h3>
            <p>Gracia: {{ v.diasGracia }} días → capital {{ v.capitalGracia | soles: v.moneda }} · TEM {{ v.tem | pct: 4 }} · cuota {{ v.cuota | soles: v.moneda }} · TCEA {{ v.tcea | pct }}</p>
            <table><thead><tr><th>N°</th><th>Fecha</th><th>Saldo inicial</th><th>Interés</th><th>Amort.</th><th>Cuota</th><th>Saldo final</th><th>Estado</th></tr></thead><tbody>
              @for (f of v.cronograma; track f.numero) {
                <tr><td>{{ f.numero }}</td><td>{{ f.fecha | fecha }}</td><td>{{ f.saldoInicial | monto }}</td><td>{{ f.interes | monto }}</td><td>{{ f.amortizacion | monto }}</td><td>{{ f.cuota | monto }}</td><td>{{ f.saldoFinal | monto }}</td><td>{{ f.estado }}</td></tr>
              }
            </tbody></table>
          </section>
        }
      </div>
    } @else if (error()) { <div class="alerta error">{{ error() }}</div> }
  `
})
export class VentaDetalle {
  private http = inject(HttpClient);
  readonly id = input.required<string>();
  readonly v = signal<VentaVista | null>(null);
  readonly error = signal('');

  constructor() {
    effect(() => {
      this.http.get<VentaVista>(`${API_URL}/negocio/ventas/${this.id()}`).subscribe({ next: (v) => this.v.set(v), error: (e: Error) => this.error.set(e.message) });
    });
  }
}
