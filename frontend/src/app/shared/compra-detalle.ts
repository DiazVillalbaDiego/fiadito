import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { VentaFila } from '../core/models';
import { FechaPipe, MontoPipe, SolesPipe, textoEstadoVenta } from '../core/formato';

/** Tarjeta de una compra con sus ítems, la tasa aplicada, el interés, las cuotas y lo que falta pagar. */
@Component({
  selector: 'app-compra-detalle',
  imports: [RouterLink, FechaPipe, MontoPipe, SolesPipe],
  template: `
    @let c = compra();
    <article class="compra">
      <div class="compra-cab">
        <div>
          <b>@if (enlace()) { <a [routerLink]="['/negocio/ventas', c.id]">Compra #{{ c.id }}</a> } @else { Compra #{{ c.id }} }</b>
          · {{ c.fechaHora | fecha: true }}
          <small>{{ c.modalidad === 'CUOTAS' ? c.nCuotas + ' cuotas' : 'Fin de mes' }} · corte {{ c.fechaCorte | fecha }} · pago {{ c.fechaPago | fecha }}</small>
        </div>
        <div class="chips">
          <span class="chip" [class.especial]="c.tasaEspecial" [title]="c.tasaEspecial ? 'Tasa distinta a la pactada' : 'Tasa pactada'">{{ c.tasaTexto }} ({{ c.teaTexto }})</span>
          <span class="chip" [class.ok]="c.estado === 'PAGADA'" [class.aviso]="c.estado === 'EN_ESTADO'">{{ estado(c.estado) }}</span>
        </div>
      </div>
      <table>
        <thead><tr><th>Ítem</th><th>Cantidad</th><th>Precio crédito</th><th>Subtotal</th></tr></thead>
        <tbody>
          @for (i of c.items; track $index) {
            <tr><td>{{ i.nombre }}</td><td>{{ i.cantidad }} {{ i.unidad }}</td><td>{{ i.precioUnitario | monto }}</td><td>{{ i.subtotal | monto }}</td></tr>
          }
        </tbody>
      </table>
      <div class="compra-cifras">
        <div><span>Monto</span><b>{{ c.monto | soles: moneda() }}</b></div>
        <div><span>Interés</span><b>{{ c.interes | soles: moneda() }}</b></div>
        <div><span>Total con interés</span><b>{{ c.total | soles: moneda() }}</b></div>
        @if (c.modalidad === 'CUOTAS') {
          <div><span>Cuotas pagadas</span><b>{{ c.cuotasPagadas }} de {{ c.nCuotas }}</b></div>
          <div><span>Cuota</span><b>{{ c.cuota | soles: moneda() }}</b></div>
        }
        @if (c.prepagado > 0) { <div><span>Pagado por adelantado</span><b>{{ c.prepagado | soles: moneda() }}</b></div> }
        <div><span>Por pagar</span><b>{{ c.porPagar | soles: moneda() }}</b></div>
      </div>
    </article>
  `
})
export class CompraDetalle {
  readonly compra = input.required<VentaFila>();
  readonly moneda = input('PEN');
  readonly enlace = input(false);

  estado(e: string): string {
    return textoEstadoVenta(e);
  }
}
