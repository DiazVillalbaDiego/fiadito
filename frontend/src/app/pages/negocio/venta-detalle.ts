import { Component, effect, inject, input, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { API_URL } from '../../core/config';
import { FechaTrabajoService } from '../../core/fecha-trabajo.service';
import { PrepagoVista, VentaVista } from '../../core/models';
import { FechaPipe, MontoPipe, PctPipe, SolesPipe, textoEfecto, textoEstadoVenta } from '../../core/formato';
import { Ayuda } from '../../shared/ayuda';

/** Detalle de una venta: ítems, tasa aplicada, condiciones pactadas, cronograma y pagos anticipados. */
@Component({
  selector: 'app-venta-detalle',
  imports: [FormsModule, RouterLink, FechaPipe, MontoPipe, PctPipe, SolesPipe, Ayuda],
  template: `
    @if (v(); as v) {
      <header class="titulo"><div><h1>Venta #{{ v.id }}</h1>
        <p><a routerLink="/negocio/ventas">Ventas</a> › <a [routerLink]="['/negocio/clientes', v.idCliente]">{{ v.cliente }}</a> · {{ v.fechaHora | fecha: true }}
          · {{ v.modalidad === 'CUOTAS' ? v.nCuotas + ' cuotas' : 'Fin de mes' }} · {{ estado(v.estado) }}</p></div></header>
      <div class="tarjetas">
        <div class="kpi"><span>Monto</span><b>{{ v.monto | soles: v.moneda }}</b></div>
        <div class="kpi"><span>Tasa aplicada</span><b>{{ v.tasaTexto }}</b><small>{{ v.teaTexto }} · {{ v.tasaEspecial ? 'distinta a la pactada' : 'tasa pactada' }}</small></div>
        @if (v.modalidad === 'FIN_MES') {
          <div class="kpi"><span>Interés al {{ v.fechaPago | fecha }}</span><b>{{ v.interesEstimado | soles: v.moneda }}</b><small>{{ v.diasHastaPago }} días</small></div>
          <div class="kpi"><span>Total a pagar</span><b>{{ v.totalEstimado | soles: v.moneda }}</b><small>capital {{ v.capitalPendiente | soles: v.moneda }}</small></div>
        } @else {
          <div class="kpi"><span>Cuota</span><b>{{ v.cuota | soles: v.moneda }}</b><small>TEM {{ v.tem | pct: 4 }}</small></div>
          <div class="kpi"><span>TCEA</span><b>{{ v.tcea | pct }}</b></div>
        }
        @if (v.totalPrepagado > 0) { <div class="kpi"><span>Pagado por adelantado</span><b>{{ v.totalPrepagado | soles: v.moneda }}</b></div> }
      </div>
      <div class="dos-columnas ancho">
        <section class="panel">
          <h3>Ítems</h3>
          <table><thead><tr><th>Ítem</th><th>Cant.</th><th>Precio crédito</th><th>Subtotal</th></tr></thead><tbody>
            @for (l of v.lineas; track l.idItem) { <tr><td>{{ l.nombre }}</td><td>{{ l.cantidad }} {{ l.unidad }}</td><td>{{ l.precioUnitario | monto }}</td><td>{{ l.subtotal | monto }}</td></tr> }
          </tbody><tfoot><tr><td colspan="3"><b>Total</b></td><td><b>{{ v.monto | soles: v.moneda }}</b></td></tr></tfoot></table>
          @if (v.modalidad === 'CUOTAS') {
            <h3>Cronograma (método francés)</h3>
            <p>Gracia: {{ v.diasGracia }} días → capital {{ v.capitalGracia | soles: v.moneda }} · TEM {{ v.tem | pct: 4 }} · cuota {{ v.cuota | soles: v.moneda }} · TCEA {{ v.tcea | pct }}</p>
            <table><thead><tr><th>N°</th><th>Fecha</th><th>Saldo inicial</th><th>Interés</th><th>Amort.</th><th>Cuota</th><th>Saldo final</th><th>Estado</th></tr></thead><tbody>
              @for (f of v.cronograma; track f.numero) {
                <tr><td>{{ f.numero }}</td><td>{{ f.fecha | fecha }}</td><td>{{ f.saldoInicial | monto }}</td><td>{{ f.interes | monto }}</td><td>{{ f.amortizacion | monto }}</td><td>{{ f.cuota | monto }}</td><td>{{ f.saldoFinal | monto }}</td><td>{{ estado(f.estado) }}</td></tr>
              } @empty { <tr><td colspan="8" class="vacio">Sin cuotas pendientes.</td></tr> }
            </tbody></table>
          }
          @if (v.prepagos.length) {
            <h3>Pagos anticipados</h3>
            <table><thead><tr><th>Fecha</th><th>Monto</th><th>Interés (días usados)</th><th>A capital</th><th>Saldo después</th><th>Efecto</th></tr></thead><tbody>
              @for (p of v.prepagos; track p.id) {
                <tr><td>{{ p.fechaReal | fecha }}</td><td>{{ p.monto | monto }}</td><td>{{ p.interes | monto }}</td><td>{{ p.capital | monto }}</td><td>{{ p.saldoDespues | monto }}</td>
                  <td>{{ efecto(p.efecto) }}@if (p.cuotasAntes !== null) { <small> · {{ p.cuotasAntes }}→{{ p.cuotasDespues }} cuotas · {{ p.cuotaAntes | monto }}→{{ p.cuotaDespues | monto }}</small> }</td></tr>
              }
            </tbody></table>
          }
        </section>
        <div>
          <section class="panel">
            <h3>Condiciones pactadas</h3>
            <dl class="datos">
              <dt>Tasa de esta venta</dt><dd>{{ v.tasaTexto }} ({{ v.teaTexto }})</dd>
              <dt>Tasa pactada</dt><dd>{{ v.condiciones.tasaPactadaTexto }} ({{ v.condiciones.teaPactadaTexto }})</dd>
              <dt>Tasa moratoria</dt><dd>{{ v.condiciones.tasaMorTexto }}</dd>
              <dt>Corte / pago</dt><dd>día {{ v.condiciones.diaCorte }} / día {{ v.condiciones.diaPago }}</dd>
              <dt>Ciclo de la venta</dt><dd>corte {{ v.fechaCorte | fecha }} · pago {{ v.fechaPago | fecha }}</dd>
              <dt>Límite / máx. meses</dt><dd>{{ v.limite | soles: v.moneda }} · {{ v.maxMeses }} meses</dd>
            </dl>
          </section>
          @if (v.estado !== 'PAGADA') {
            <section class="panel">
              <h3>Pago anticipado <app-ayuda texto="El cliente adelanta todo o parte de su deuda: solo paga el interés de los días usados hasta hoy y el resto baja el capital." /></h3>
              <div class="fila">
                <label>Fecha del pago <input type="date" [(ngModel)]="fechaPrepago" (ngModelChange)="limpiar()" /></label>
                <label>Monto <input type="number" step="0.01" min="0.01" [(ngModel)]="montoPrepago" (ngModelChange)="limpiar()" /></label>
              </div>
              @if (v.modalidad === 'CUOTAS') {
                <p class="nota">¿Qué prefiere el cliente con el dinero extra?</p>
                <label class="check"><input type="radio" name="op" value="REDUCIR_CUOTA" [(ngModel)]="opcion" (ngModelChange)="limpiar()" /> Pagar cuotas más bajas (mismo número de cuotas)</label>
                <label class="check"><input type="radio" name="op" value="REDUCIR_PLAZO" [(ngModel)]="opcion" (ngModelChange)="limpiar()" /> Terminar antes (misma cuota, menos cuotas)</label>
              }
              <div class="botones">
                <button class="btn sec" [disabled]="!montoPrepago || !fechaPrepago" (click)="simularPrepago()">Calcular</button>
                <button class="btn" [disabled]="!previa() || guardando()" (click)="registrarPrepago()">Registrar pago</button>
              </div>
              @if (previa(); as p) {
                <dl class="datos">
                  <dt>Capital a la fecha</dt><dd>{{ p.capitalBase | soles: p.moneda }}</dd>
                  <dt>Interés de {{ p.dias }} días usados</dt><dd>{{ p.interes | soles: p.moneda }}</dd>
                  <dt>Deuda al {{ p.fechaReal | fecha }}</dt><dd>{{ p.deuda | soles: p.moneda }}</dd>
                  <dt>Pago</dt><dd>{{ p.monto | soles: p.moneda }} ({{ p.interes | monto }} a interés y {{ p.capital | monto }} a capital)</dd>
                  <dt>Saldo después</dt><dd>{{ p.saldoDespues | soles: p.moneda }}</dd>
                  <dt>Resultado</dt><dd>{{ efecto(p.efecto) }}</dd>
                  @if (p.cuotasAntes !== null && p.efecto !== 'CANCELACION') {
                    <dt>Cuotas</dt><dd>{{ p.cuotasAntes }} de {{ p.cuotaAntes | soles: p.moneda }} → {{ p.cuotasDespues }} de {{ p.cuotaDespues | soles: p.moneda }}</dd>
                  }
                  <dt>Interés que se ahorra</dt><dd>{{ p.ahorro | soles: p.moneda }}</dd>
                </dl>
                @if (p.cronograma.length) {
                  <h3>Nuevo cronograma</h3>
                  <p class="nota">El saldo inicial es el saldo llevado al inicio del periodo de la cuota, así solo se cobran los días usados.</p>
                  <table><thead><tr><th>N°</th><th>Fecha</th><th>Saldo ini.</th><th>Interés</th><th>Cuota</th></tr></thead><tbody>
                    @for (f of p.cronograma; track f.numero) { <tr><td>{{ f.numero }}</td><td>{{ f.fecha | fecha }}</td><td>{{ f.saldoInicial | monto }}</td><td>{{ f.interes | monto }}</td><td>{{ f.cuota | monto }}</td></tr> }
                  </tbody></table>
                }
              }
              @if (mensaje()) { <div class="alerta ok">{{ mensaje() }}</div> }
              @if (errorPrepago()) { <div class="alerta error">{{ errorPrepago() }}</div> }
            </section>
          }
        </div>
      </div>
    } @else if (error()) { <div class="alerta error">{{ error() }}</div> }
  `
})
export class VentaDetalle {
  private http = inject(HttpClient);
  private fecha = inject(FechaTrabajoService);
  readonly id = input.required<string>();
  readonly v = signal<VentaVista | null>(null);
  readonly error = signal('');
  readonly previa = signal<PrepagoVista | null>(null);
  readonly errorPrepago = signal('');
  readonly mensaje = signal('');
  readonly guardando = signal(false);
  fechaPrepago = '';
  montoPrepago: number | null = null;
  opcion = 'REDUCIR_CUOTA';

  constructor() {
    effect(() => {
      this.fechaPrepago = this.fecha.hoy();
      this.cargar();
    });
  }

  private cargar(): void {
    this.http.get<VentaVista>(`${API_URL}/negocio/ventas/${this.id()}`).subscribe({ next: (v) => this.v.set(v), error: (e: Error) => this.error.set(e.message) });
  }

  private cuerpo() {
    return { fechaReal: this.fechaPrepago, monto: this.montoPrepago, opcion: this.v()?.modalidad === 'CUOTAS' ? this.opcion : null };
  }

  limpiar(): void {
    this.previa.set(null);
    this.errorPrepago.set('');
    this.mensaje.set('');
  }

  simularPrepago(): void {
    this.limpiar();
    this.http.post<PrepagoVista>(`${API_URL}/negocio/ventas/${this.id()}/prepago/simular`, this.cuerpo()).subscribe({
      next: (p) => this.previa.set(p),
      error: (e: Error) => this.errorPrepago.set(e.message)
    });
  }

  registrarPrepago(): void {
    this.guardando.set(true);
    this.errorPrepago.set('');
    this.http.post<PrepagoVista>(`${API_URL}/negocio/ventas/${this.id()}/prepago`, this.cuerpo()).subscribe({
      next: (p) => {
        this.previa.set(null);
        this.montoPrepago = null;
        this.mensaje.set(`Pago anticipado registrado: ${this.efecto(p.efecto).toLowerCase()}.`);
        this.guardando.set(false);
        this.cargar();
      },
      error: (e: Error) => { this.errorPrepago.set(e.message); this.guardando.set(false); }
    });
  }

  estado(e: string | null): string {
    return textoEstadoVenta(e);
  }

  efecto(e: string): string {
    return textoEfecto(e);
  }
}
