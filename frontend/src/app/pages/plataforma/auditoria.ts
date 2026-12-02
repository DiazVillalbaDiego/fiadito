import { Component, OnInit, inject, signal } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { API_URL } from '../../core/config';
import { AuditoriaFila, Pagina } from '../../core/models';
import { FechaPipe } from '../../core/formato';

/** Pantalla 07: registro de todas las operaciones (trazabilidad). */
@Component({
  selector: 'app-auditoria',
  imports: [FormsModule, FechaPipe],
  template: `
    <header class="titulo"><div><h1>Auditoría</h1><p>Registro de todas las operaciones (no muestra datos personales)</p></div></header>
    <div class="dos-columnas ancho">
      <section class="panel">
        <div class="fila">
          <select [(ngModel)]="operacion" (ngModelChange)="cargar(0)">
            <option value="">Todas las operaciones</option>
            @for (o of operaciones; track o) { <option [value]="o">{{ o }}</option> }
          </select>
        </div>
        <table>
          <thead><tr><th>Fecha y hora</th><th>Usuario</th><th>Operación</th><th>Tabla · id</th><th>IP</th></tr></thead>
          <tbody>
            @for (a of pagina()?.contenido ?? []; track a.id) {
              <tr class="clic" [class.sel]="sel()?.id === a.id" (click)="sel.set(a)">
                <td>{{ a.fechaHora | fecha: true }}</td><td>{{ a.usuario }}</td><td><code>{{ a.operacion }}</code></td>
                <td>{{ a.tabla }} · {{ a.idRegistro }}</td><td>{{ a.ip ?? '—' }}</td>
              </tr>
            }
          </tbody>
        </table>
        @if (pagina(); as p) {
          <div class="paginas">
            <button class="link" [disabled]="p.pagina === 0" (click)="cargar(p.pagina - 1)">‹ Anterior</button>
            Página {{ p.pagina + 1 }} de {{ p.totalPaginas || 1 }} · {{ p.total }} registros
            <button class="link" [disabled]="p.pagina + 1 >= p.totalPaginas" (click)="cargar(p.pagina + 1)">Siguiente ›</button>
          </div>
        }
      </section>
      <section class="panel">
        <h3>Detalle del cambio</h3>
        @if (sel(); as a) {
          <p><b>Operación:</b> {{ a.operacion }}<br><b>Registro:</b> {{ a.tabla }} · {{ a.idRegistro }}<br><b>Fecha:</b> {{ a.fechaHora | fecha: true }}</p>
          <p><b>Valor anterior</b></p><pre>{{ a.valorAnterior ?? '— (registro nuevo)' }}</pre>
          <p><b>Valor nuevo</b></p><pre>{{ a.valorNuevo ?? '—' }}</pre>
        } @else { <p class="nota">Elige una fila para ver qué cambió.</p> }
      </section>
    </div>
  `
})
export class AuditoriaPage implements OnInit {
  private http = inject(HttpClient);
  readonly pagina = signal<Pagina<AuditoriaFila> | null>(null);
  readonly sel = signal<AuditoriaFila | null>(null);
  operacion = '';
  readonly operaciones = ['LOGIN', 'LOGIN_FALLIDO', 'LOGOUT', 'ALTA_TIENDA', 'BAJA_TIENDA', 'ALTA_CLIENTE', 'EDITAR_CLIENTE',
    'VENTA_FIN_MES', 'VENTA_CUOTAS', 'GENERAR_ESTADO_CUENTA', 'PAGO', 'ALTA_ITEM', 'EDITAR_ITEM', 'ALTA_TASA_MAXIMA'];

  ngOnInit(): void {
    this.cargar(0);
  }

  cargar(n: number): void {
    let params = new HttpParams().set('pagina', n);
    if (this.operacion) params = params.set('operacion', this.operacion);
    this.http.get<Pagina<AuditoriaFila>>(`${API_URL}/plataforma/auditoria`, { params }).subscribe((p) => this.pagina.set(p));
  }
}
