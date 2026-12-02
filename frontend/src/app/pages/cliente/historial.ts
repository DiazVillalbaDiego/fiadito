import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { API_URL } from '../../core/config';
import { Movimiento } from '../../core/models';
import { FechaPipe, SolesPipe } from '../../core/formato';

/** Pantalla 23: compras, pagos y estados de cuenta anteriores del cliente. */
@Component({
  selector: 'app-historial',
  imports: [FechaPipe, SolesPipe],
  template: `
    <header class="titulo"><div><h1>Historial</h1><p>Tus compras, pagos y estados de cuenta anteriores</p></div></header>
    <div class="chips filtros">
      @for (f of filtros; track f.valor) { <button class="chip" [class.activo]="filtro() === f.valor" (click)="filtro.set(f.valor)">{{ f.texto }}</button> }
    </div>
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
  `
})
export class Historial implements OnInit {
  private http = inject(HttpClient);
  readonly movs = signal<Movimiento[]>([]);
  readonly filtro = signal('');
  readonly filtros = [{ valor: '', texto: 'Todo' }, { valor: 'COMPRA', texto: 'Compras' }, { valor: 'PAGO', texto: 'Pagos' }, { valor: 'ESTADO_CUENTA', texto: 'Estados de cuenta' }];
  readonly visibles = computed(() => this.movs().filter((m) => !this.filtro() || m.tipo === this.filtro()));

  ngOnInit(): void {
    this.http.get<Movimiento[]>(`${API_URL}/portal/historial`).subscribe((m) => this.movs.set(m));
  }
}
