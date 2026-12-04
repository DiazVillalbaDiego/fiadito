import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { API_URL } from '../../core/config';
import { Movimiento, VentaFila } from '../../core/models';
import { FechaPipe, SolesPipe } from '../../core/formato';
import { CompraDetalle } from '../../shared/compra-detalle';

/** Pantalla 23: compras con su detalle, pagos y estados de cuenta anteriores del cliente. */
@Component({
  selector: 'app-historial',
  imports: [FechaPipe, SolesPipe, CompraDetalle],
  template: `
    <header class="titulo"><div><h1>Historial</h1><p>Tus compras, pagos y estados de cuenta anteriores</p></div></header>
    <div class="chips filtros">
      @for (f of filtros; track f.valor) { <button class="chip" [class.activo]="filtro() === f.valor" (click)="filtro.set(f.valor)">{{ f.texto }}</button> }
    </div>
    @if (filtro() === 'COMPRA') {
      <div class="compras">
        @for (c of compras(); track c.id) { <app-compra-detalle [compra]="c" /> }
        @empty { <section class="panel"><p class="vacio">Sin compras.</p></section> }
      </div>
    } @else {
      <section class="panel">
        <table>
          <thead><tr><th>Fecha</th><th>Movimiento</th><th>Modalidad</th><th>Monto</th><th>Estado</th></tr></thead>
          <tbody>
            @for (m of visibles(); track $index) {
              <tr><td>{{ m.fecha | fecha }}</td><td>{{ m.descripcion }}</td><td>{{ m.modalidad ?? '—' }}</td><td>{{ m.monto | soles }}</td><td>{{ m.estado }}</td></tr>
            } @empty { <tr><td colspan="5" class="vacio">Sin movimientos.</td></tr> }
          </tbody>
        </table>
      </section>
    }
  `
})
export class Historial implements OnInit {
  private http = inject(HttpClient);
  readonly movs = signal<Movimiento[]>([]);
  readonly compras = signal<VentaFila[]>([]);
  readonly filtro = signal('');
  readonly filtros = [{ valor: '', texto: 'Todo' }, { valor: 'COMPRA', texto: 'Compras (detalle)' }, { valor: 'PAGO', texto: 'Pagos' }, { valor: 'ESTADO_CUENTA', texto: 'Estados de cuenta' }];
  readonly visibles = computed(() => this.movs().filter((m) => !this.filtro() || m.tipo === this.filtro()));

  ngOnInit(): void {
    this.http.get<Movimiento[]>(`${API_URL}/portal/historial`).subscribe((m) => this.movs.set(m));
    this.http.get<VentaFila[]>(`${API_URL}/portal/compras`).subscribe((c) => this.compras.set(c));
  }
}
