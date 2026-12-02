import { Component, OnInit, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { API_URL } from '../../core/config';
import { VentaVista } from '../../core/models';
import { FechaPipe, MontoPipe, PctPipe, SolesPipe } from '../../core/formato';

/** Pantalla 22: cronograma de las compras en cuotas del cliente. */
@Component({
  selector: 'app-mi-cronograma',
  imports: [FechaPipe, MontoPipe, PctPipe, SolesPipe],
  template: `
    <header class="titulo"><div><h1>Mi cronograma</h1><p>Compras en cuotas (método francés, cuotas fijas cada 30 días)</p></div></header>
    @for (v of ventas(); track v.id) {
      <section class="panel">
        <h3>{{ v.lineas[0]?.nombre }} · {{ v.fechaHora | fecha }}</h3>
        <div class="tarjetas">
          <div class="kpi"><span>Monto de la compra</span><b>{{ v.monto | soles: v.moneda }}</b></div>
          <div class="kpi"><span>Con {{ v.diasGracia }} días de gracia</span><b>{{ v.capitalGracia | soles: v.moneda }}</b><small>capitalizado al {{ v.fechaPago | fecha }}</small></div>
          <div class="kpi"><span>Cuota mensual</span><b>{{ v.cuota | soles: v.moneda }}</b></div>
          <div class="kpi"><span>TCEA</span><b>{{ v.tcea | pct }}</b><small>sin comisiones</small></div>
        </div>
        <table>
          <thead><tr><th>N°</th><th>Fecha de pago</th><th>Saldo inicial</th><th>Interés</th><th>Amortización</th><th>Cuota</th><th>Saldo final</th><th>Estado</th></tr></thead>
          <tbody>
            @for (f of v.cronograma; track f.numero) {
              <tr><td>{{ f.numero }}</td><td>{{ f.fecha | fecha }}</td><td>{{ f.saldoInicial | monto }}</td><td>{{ f.interes | monto }}</td><td>{{ f.amortizacion | monto }}</td>
                <td>{{ f.cuota | monto }}</td><td>{{ f.saldoFinal | monto }}</td><td>{{ f.estado === 'PAGADA' ? 'Pagada' : 'Pendiente' }}</td></tr>
            }
          </tbody>
        </table>
        <p class="nota">La cuota de cada mes se suma a tu estado de cuenta de ese mes.</p>
      </section>
    } @empty { <section class="panel"><p class="vacio">No tienes compras en cuotas.</p></section> }
  `
})
export class MiCronograma implements OnInit {
  private http = inject(HttpClient);
  readonly ventas = signal<VentaVista[]>([]);

  ngOnInit(): void {
    this.http.get<VentaVista[]>(`${API_URL}/portal/cronograma`).subscribe((v) => this.ventas.set(v));
  }
}
