import { Component, OnInit, inject, input, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { API_URL } from '../../core/config';
import { FechaTrabajoService } from '../../core/fecha-trabajo.service';
import { PagoVista } from '../../core/models';
import { FechaPipe, MontoPipe, PctPipe, SolesPipe } from '../../core/formato';
import { Ayuda } from '../../shared/ayuda';

/** Pantalla 20: registrar el pago total de un estado de cuenta con el desglose de mora y la prelación. */
@Component({
  selector: 'app-registrar-pago',
  imports: [FormsModule, RouterLink, FechaPipe, MontoPipe, PctPipe, SolesPipe, Ayuda],
  template: `
    <header class="titulo"><div><h1>Registrar pago</h1>@if (v(); as v) { <p>{{ v.cliente }} · Estado de cuenta del {{ v.fechaCorte | fecha }}</p> }</div></header>
    @if (hecho(); as h) {
      <section class="panel">
        <div class="alerta ok">Pago registrado por {{ h.total | soles }} el {{ h.fechaReal | fecha }}.</div>
        <a class="btn" [routerLink]="['/negocio/estados-cuenta', h.idEstadoCuenta]">Ver estado de cuenta</a>
      </section>
    } @else {
      <div class="dos-columnas">
        <section class="panel">
          <h3>Datos del pago</h3>
          <label>Fecha real del pago <app-ayuda texto="Si es después de la fecha de pago pactada, se calcula la mora." />
            <input type="date" [(ngModel)]="fechaReal" (ngModelChange)="simular()" /></label>
          <label>Monto recibido (S/) <app-ayuda texto="Debe ser igual al total: no se aceptan pagos parciales." />
            <input type="number" step="0.01" [(ngModel)]="monto" /></label>
          <p class="nota">No se aceptan pagos parciales: el monto debe ser igual al total.</p>
          @if (error()) { <div class="alerta error">{{ error() }}</div> }
          <div class="botones"><a class="btn sec" routerLink="/negocio/pagos">Cancelar</a><button class="btn" [disabled]="!v() || guardando()" (click)="registrar()">Registrar pago</button></div>
        </section>
        @if (v(); as v) {
          <section class="panel">
            <h3>Desglose @if (v.diasMora > 0) { <span class="chip mal">{{ v.diasMora }} días de mora</span> }</h3>
            <table>
              <thead><tr><th>Concepto</th><th>Detalle</th><th>Monto</th></tr></thead>
              <tbody>
                <tr><td>Deuda del ciclo</td><td>Capital + interés compensatorio al {{ v.fechaPago | fecha }}</td><td>{{ v.deuda | monto }}</td></tr>
                @if (v.diasMora > 0) {
                  <tr><td>Interés compensatorio en mora</td><td>{{ v.tasaTexto }} · {{ v.diasMora }} días</td><td>{{ v.intCompMora | monto }}</td></tr>
                  <tr><td><b>Intereses por mora</b></td><td>{{ v.tasaMorTexto }} · {{ v.diasMora }} días</td><td>{{ v.intMoratorio | monto }}</td></tr>
                }
              </tbody>
              <tfoot><tr><td colspan="2"><b>Total a pagar</b></td><td><b>{{ v.total | monto }}</b></td></tr></tfoot>
            </table>
            <p><b>Imputación del pago (prelación)</b><br>
              1) Intereses por mora {{ v.imputadoMora | soles }} → 2) Interés compensatorio {{ v.imputadoInteres | soles }} → 3) Capital {{ v.imputadoCapital | soles }}</p>
            @if (v.tcea !== null) { <p>TCEA efectiva de este ciclo{{ v.diasMora > 0 ? ' con mora' : '' }}: <b>{{ v.tcea | pct }}</b></p> }
          </section>
        }
      </div>
    }
  `
})
export class RegistrarPago implements OnInit {
  private http = inject(HttpClient);
  private fecha = inject(FechaTrabajoService);
  readonly id = input.required<string>();
  readonly v = signal<PagoVista | null>(null);
  readonly hecho = signal<PagoVista | null>(null);
  readonly error = signal('');
  readonly guardando = signal(false);
  fechaReal = '';
  monto: number | null = null;

  ngOnInit(): void {
    this.fechaReal = this.fecha.hoy();
    this.simular();
  }

  simular(): void {
    this.error.set('');
    this.http.post<PagoVista>(`${API_URL}/negocio/pagos/simular`, { idEstadoCuenta: Number(this.id()), fechaReal: this.fechaReal }).subscribe({
      next: (v) => { this.monto = v.total; this.v.set(v); },
      error: (e: Error) => { this.v.set(null); this.error.set(e.message); }
    });
  }

  registrar(): void {
    this.error.set('');
    this.guardando.set(true);
    this.http.post<PagoVista>(`${API_URL}/negocio/pagos`, { idEstadoCuenta: Number(this.id()), fechaReal: this.fechaReal, monto: this.monto }).subscribe({
      next: (v) => this.hecho.set(v),
      error: (e: Error) => { this.error.set(e.message); this.guardando.set(false); }
    });
  }
}
