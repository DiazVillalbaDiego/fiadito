import { Component, effect, inject, input, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { API_URL } from '../../core/config';
import { FechaTrabajoService } from '../../core/fecha-trabajo.service';
import { ClienteDetalle } from '../../core/models';
import { FechaPipe, MontoPipe, SolesPipe, textoSituacion } from '../../core/formato';
import { CompraDetalle } from '../../shared/compra-detalle';
import { Dni } from '../../shared/dni';

/** Pantalla 14: detalle del cliente con sus condiciones, consentimiento, compras, estados de cuenta y pagos. */
@Component({
  selector: 'app-cliente-detalle',
  imports: [RouterLink, FechaPipe, MontoPipe, SolesPipe, CompraDetalle, Dni],
  template: `
    @if (d(); as c) {
      <header class="titulo">
        <div><h1>{{ c.nombres }}</h1><p><a routerLink="/negocio/clientes">Clientes</a> › Detalle · DNI <app-dni [dni]="c.dni" /> · {{ c.distrito }} · {{ c.telefono }}</p></div>
        <div class="botones">
          <a class="btn sec" [routerLink]="['/negocio/clientes', c.id, 'editar']">Editar</a>
          <a class="btn" routerLink="/negocio/nueva-venta" [queryParams]="{ cliente: c.id }">+ Nueva venta</a>
        </div>
      </header>
      <div class="tarjetas">
        <div class="kpi"><span>Límite de crédito</span><b>{{ c.condicion.limiteCredito | soles: c.condicion.moneda }}</b></div>
        <div class="kpi"><span>Deuda actual</span><b>{{ c.deuda | soles: c.condicion.moneda }}</b><small>capital pendiente</small></div>
        <div class="kpi"><span>Disponible</span><b>{{ c.disponible | soles: c.condicion.moneda }}</b></div>
        <div class="kpi" [class.alerta-kpi]="c.situacion === 'EN_MORA'"><span>Próximo pago</span><b>{{ c.proximoTotal | soles: c.condicion.moneda }}</b>
          <small>{{ c.proximoPago | fecha }} · {{ situacion(c) }}</small></div>
      </div>
      <div class="dos-columnas">
        <section class="panel">
          <h3>Condiciones pactadas</h3>
          <dl class="datos">
            <dt>Tasa</dt><dd>{{ c.condicion.tasaTexto }}</dd>
            <dt>Equivale a</dt><dd>{{ c.condicion.teaTexto }}</dd>
            <dt>Tasa moratoria</dt><dd>{{ c.condicion.tasaMorTexto }}</dd>
            <dt>Moneda</dt><dd>{{ c.condicion.moneda === 'USD' ? 'Dólares (USD)' : 'Soles (PEN)' }}</dd>
            <dt>Límite de crédito</dt><dd>{{ c.condicion.limiteCredito | soles: c.condicion.moneda }}</dd>
            <dt>Corte / pago</dt><dd>día {{ c.condicion.diaCorte }} ({{ c.condicion.horaCorte.substring(0, 5) }}) / día {{ c.condicion.diaPago }}</dd>
            <dt>Máx. meses</dt><dd>{{ c.condicion.maxMeses }}</dd>
          </dl>
        </section>
        <section class="panel">
          <h3>Datos y consentimiento (Ley N° 29733)</h3>
          <dl class="datos">
            <dt>Correo</dt><dd>{{ c.correo ?? '—' }}</dd>
            <dt>Dirección</dt><dd>{{ c.direccion }}, {{ c.distrito }}</dd>
            <dt>Tratamiento de datos</dt><dd>{{ c.consentimiento.tratamiento ? '✓ ' + (c.consentimiento.tratamiento | fecha: true) : 'Pendiente' }}</dd>
            <dt>Seguridad y confidencialidad</dt><dd>{{ c.consentimiento.confidencialidad ? '✓ ' + (c.consentimiento.confidencialidad | fecha: true) : 'Pendiente' }}</dd>
            <dt>Almacenamiento</dt><dd>{{ c.consentimiento.almacenamiento ? '✓ ' + (c.consentimiento.almacenamiento | fecha: true) : 'Pendiente' }}</dd>
            <dt>Acceso al portal</dt><dd>{{ c.tieneAcceso ? 'Sí' : 'No' }}</dd>
          </dl>
          @if (!c.consentimiento.tratamiento || !c.consentimiento.confidencialidad || !c.consentimiento.almacenamiento) {
            <p class="nota">Falta alguna autorización: edita el cliente y marca las tres casillas.</p>
          }
        </section>
      </div>
      <section class="panel">
        <div class="pestanas">
          @for (p of pestanas; track p) { <button [class.activo]="pestana() === p" (click)="pestana.set(p)">{{ p }} ({{ cantidad(c, p) }})</button> }
        </div>
        @switch (pestana()) {
          @case ('Compras') {
            <div class="compras">
              @for (v of c.compras; track v.id) { <app-compra-detalle [compra]="v" [moneda]="c.condicion.moneda" [enlace]="true" /> }
              @empty { <p class="vacio">Sin compras.</p> }
            </div>
          }
          @case ('Estados de cuenta') {
            <table><thead><tr><th>Corte</th><th>Pago</th><th>Total</th><th>Estado</th><th></th></tr></thead><tbody>
              @for (e of c.estados; track e.id) {
                <tr><td>{{ e.fechaCorte | fecha }}</td><td>{{ e.fechaPago | fecha }}</td><td>{{ e.total | monto }}</td><td>{{ e.estado }}</td>
                  <td><a [routerLink]="['/negocio/estados-cuenta', e.id]">Ver ›</a></td></tr>
              } @empty { <tr><td colspan="5" class="vacio">Sin estados de cuenta.</td></tr> }
            </tbody></table>
          }
          @case ('Pagos') {
            <table><thead><tr><th>Fecha</th><th>Estado de cuenta</th><th>Mora</th><th>Total</th></tr></thead><tbody>
              @for (p of c.pagos; track p.id) {
                <tr><td>{{ p.fechaReal | fecha }}</td><td>Corte {{ p.fechaCorte | fecha }}</td><td>{{ p.diasMora }} días</td><td>{{ p.total | monto }}</td></tr>
              } @empty { <tr><td colspan="4" class="vacio">Sin pagos.</td></tr> }
            </tbody></table>
          }
        }
      </section>
    } @else if (error()) { <div class="alerta error">{{ error() }}</div> }
  `
})
export class ClienteDetallePage {
  private http = inject(HttpClient);
  private fecha = inject(FechaTrabajoService);
  readonly id = input.required<string>();
  readonly d = signal<ClienteDetalle | null>(null);
  readonly error = signal('');
  readonly pestanas = ['Compras', 'Estados de cuenta', 'Pagos'];
  readonly pestana = signal('Compras');

  constructor() {
    effect(() => {
      const id = this.id();
      this.fecha.fecha();
      this.http.get<ClienteDetalle>(`${API_URL}/negocio/clientes/${id}`, { params: this.fecha.params() })
        .subscribe({ next: (d) => this.d.set(d), error: (e: Error) => this.error.set(e.message) });
    });
  }

  situacion(c: ClienteDetalle): string {
    return textoSituacion(c.situacion, c.diasMora);
  }

  cantidad(c: ClienteDetalle, p: string): number {
    return p === 'Compras' ? c.compras.length : p === 'Pagos' ? c.pagos.length : c.estados.length;
  }
}
