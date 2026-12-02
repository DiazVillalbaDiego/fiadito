import { Component, OnInit, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { API_URL } from '../../core/config';
import { AuthService } from '../../core/auth.service';
import { MiDeuda } from '../../core/models';
import { FechaPipe, MontoPipe, SolesPipe, textoSituacion } from '../../core/formato';

/** Pantalla 21: el cliente ve cuánto debe, cuándo pagar y su crédito disponible. */
@Component({
  selector: 'app-mi-deuda',
  imports: [FechaPipe, MontoPipe, SolesPipe],
  template: `
    <header class="titulo"><div><h1>Hola, {{ primerNombre() }}</h1>@if (d(); as d) { <p>{{ d.tienda }} · consulta de tu cuenta</p> }</div></header>
    @if (error()) { <div class="alerta error">{{ error() }}</div> }
    @if (d(); as d) {
      <div class="tarjetas">
        <div class="kpi" [class.alerta-kpi]="d.situacion === 'EN_MORA'">
          @if (d.estadoPendiente; as e) { <span>A pagar el {{ e.fechaPago | fecha }}</span><b>{{ e.total | soles: d.moneda }}</b><small>Estado de cuenta del {{ e.fechaCorte | fecha }} · {{ situacion(d) }}</small> }
          @else { <span>A pagar</span><b>{{ 0 | soles: d.moneda }}</b><small>No tienes estados de cuenta pendientes</small> }
        </div>
        @if (d.proximaCuota; as q) {
          <div class="kpi"><span>Próxima cuota ({{ q.fechaVenc | fecha }})</span><b>{{ q.monto | soles: d.moneda }}</b><small>{{ q.descripcion }} · {{ q.numero }} de {{ q.de }}</small></div>
        }
        <div class="kpi"><span>Crédito disponible</span><b>{{ d.disponible | soles: d.moneda }}</b><small>Límite {{ d.limite | soles: d.moneda }}</small></div>
      </div>
      @if (d.estadoPendiente; as e) {
        <section class="panel">
          <h3>Estado de cuenta · corte {{ e.fechaCorte | fecha }}</h3>
          <table>
            <thead><tr><th>Fecha</th><th>Compra</th><th>Monto</th><th>Días</th><th>Interés</th><th>Subtotal</th></tr></thead>
            <tbody>
              @for (c of e.compras; track c.idVenta) { <tr><td>{{ c.fechaHora | fecha }}</td><td>#{{ c.idVenta }} · {{ c.descripcion }}</td><td>{{ c.monto | monto }}</td><td>{{ c.dias }}</td><td>{{ c.interes | monto }}</td><td>{{ c.subtotal | monto }}</td></tr> }
              @for (q of e.cuotas; track q.numero) { <tr><td>{{ q.fechaVenc | fecha }}</td><td>Cuota {{ q.numero }} de {{ q.de }} · {{ q.descripcion }}</td><td>{{ q.amortizacion | monto }}</td><td>—</td><td>{{ q.interes | monto }}</td><td>{{ q.monto | monto }}</td></tr> }
            </tbody>
            <tfoot><tr><td colspan="2"><b>Total a pagar el {{ e.fechaPago | fecha }}</b></td><td>{{ e.capital | monto }}</td><td></td><td>{{ e.interes | monto }}</td><td><b>{{ e.total | monto }}</b></td></tr></tfoot>
          </table>
        </section>
      }
      @if (d.comprasDelCiclo.length) {
        <section class="panel">
          <h3>Compras que irán en tu próximo estado de cuenta</h3>
          <table><tbody>
            @for (c of d.comprasDelCiclo; track c.idVenta) { <tr><td>{{ c.fechaHora | fecha }}</td><td>{{ c.descripcion }}</td><td>{{ c.monto | soles: d.moneda }}</td><td>se paga el {{ c.fechaPago | fecha }} (+ {{ c.interesAlPago | monto }} de interés)</td></tr> }
          </tbody></table>
        </section>
      }
      <section class="panel">
        <h3>¿Qué pasa si pago tarde?</h3>
        <p>Si pagas después de tu fecha de pago, se suma el interés de esos días más los intereses por mora ({{ d.tasaMorTexto }}). Solo se acepta el pago total.</p>
        <p class="nota">Solo puedes consultar. Para pagar, acércate a la tienda. Tus datos están protegidos según la Ley N° 29733.</p>
      </section>
    }
  `
})
export class MiDeudaPage implements OnInit {
  private http = inject(HttpClient);
  private auth = inject(AuthService);
  readonly d = signal<MiDeuda | null>(null);
  readonly error = signal('');

  ngOnInit(): void {
    this.http.get<MiDeuda>(`${API_URL}/portal/mi-deuda`).subscribe({ next: (d) => this.d.set(d), error: (e: Error) => this.error.set(e.message) });
  }

  primerNombre(): string {
    return (this.auth.sesion()?.nombre ?? '').split(' ')[0];
  }

  situacion(d: MiDeuda): string {
    return textoSituacion(d.situacion, d.diasMora);
  }
}
