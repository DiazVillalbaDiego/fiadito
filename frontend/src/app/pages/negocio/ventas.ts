import { Component, OnInit, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { API_URL } from '../../core/config';
import { VentaFila } from '../../core/models';
import { FechaPipe, MontoPipe, SolesPipe, textoEstadoVenta } from '../../core/formato';

/** Ventas al crédito de la tienda con su tasa, interés y lo que falta cobrar, con filtros. */
@Component({
  selector: 'app-ventas',
  imports: [FormsModule, RouterLink, FechaPipe, MontoPipe, SolesPipe],
  template: `
    <header class="titulo">
      <div><h1>Ventas</h1><p>{{ visibles().length }} de {{ lista().length }} ventas al crédito</p></div>
      <a class="btn" routerLink="/negocio/nueva-venta">+ Nueva venta</a>
    </header>
    <div class="tarjetas">
      <div class="kpi"><span>Vendido al crédito</span><b>{{ suma('monto') | soles }}</b><small>{{ visibles().length }} ventas</small></div>
      <div class="kpi"><span>Interés de las ventas</span><b>{{ suma('interes') | soles }}</b></div>
      <div class="kpi"><span>Por cobrar</span><b>{{ suma('porPagar') | soles }}</b></div>
      <div class="kpi"><span>Con tasa distinta a la pactada</span><b>{{ especiales() }}</b></div>
    </div>
    <section class="panel">
      <div class="fila">
        <input class="buscar" placeholder="⌕ Buscar por cliente o ítem" [(ngModel)]="texto" />
        <label>Desde <input type="date" [(ngModel)]="desde" /></label>
        <label>Hasta <input type="date" [(ngModel)]="hasta" /></label>
        <label>Modalidad <select [(ngModel)]="modalidad"><option value="">Todas</option><option value="FIN_MES">Fin de mes</option><option value="CUOTAS">Cuotas</option></select></label>
        <label>Estado <select [(ngModel)]="estadoFiltro"><option value="">Todos</option><option value="PENDIENTE">Pendiente</option><option value="EN_ESTADO">En estado de cuenta</option><option value="PAGADA">Pagada</option></select></label>
      </div>
      <table>
        <thead><tr><th>Fecha</th><th>Venta</th><th>Cliente</th><th>Modalidad</th><th>Tasa aplicada</th><th>Monto</th><th>Interés</th><th>Total</th><th>Por pagar</th><th>Pago</th><th>Estado</th><th></th></tr></thead>
        <tbody>
          @for (v of visibles(); track v.id) {
            <tr>
              <td>{{ v.fechaHora | fecha: true }}</td>
              <td>#{{ v.id }} · {{ v.descripcion }}</td>
              <td><a [routerLink]="['/negocio/clientes', v.idCliente]">{{ v.cliente }}</a></td>
              <td>{{ v.modalidad === 'CUOTAS' ? v.cuotasPagadas + '/' + v.nCuotas + ' cuotas' : 'Fin de mes' }}</td>
              <td><span class="chip" [class.especial]="v.tasaEspecial" [title]="v.tasaEspecial ? 'Distinta a la pactada' : 'Tasa pactada'">{{ v.tasaTexto }}</span><br /><small class="sub">{{ v.teaTexto }}</small></td>
              <td>{{ v.monto | monto }}</td><td>{{ v.interes | monto }}</td><td>{{ v.total | monto }}</td><td>{{ v.porPagar | monto }}</td>
              <td>{{ v.fechaPago | fecha }}</td>
              <td><span class="chip" [class.ok]="v.estado === 'PAGADA'" [class.aviso]="v.estado === 'EN_ESTADO'">{{ estado(v.estado) }}</span></td>
              <td><a [routerLink]="['/negocio/ventas', v.id]">Ver ›</a></td>
            </tr>
          } @empty { <tr><td colspan="12" class="vacio">No hay ventas con ese filtro.</td></tr> }
        </tbody>
      </table>
    </section>
  `
})
export class Ventas implements OnInit {
  private http = inject(HttpClient);
  readonly lista = signal<VentaFila[]>([]);
  texto = '';
  desde = '';
  hasta = '';
  modalidad = '';
  estadoFiltro = '';

  visibles(): VentaFila[] {
    const t = this.texto.trim().toLowerCase();
    return this.lista().filter((v) => {
      const dia = v.fechaHora.substring(0, 10);
      return (!t || v.cliente.toLowerCase().includes(t) || v.descripcion.toLowerCase().includes(t))
        && (!this.desde || dia >= this.desde) && (!this.hasta || dia <= this.hasta)
        && (!this.modalidad || v.modalidad === this.modalidad) && (!this.estadoFiltro || v.estado === this.estadoFiltro);
    });
  }

  especiales(): number {
    return this.visibles().filter((v) => v.tasaEspecial).length;
  }

  ngOnInit(): void {
    this.http.get<VentaFila[]>(`${API_URL}/negocio/ventas`).subscribe((l) => this.lista.set(l));
  }

  suma(campo: 'monto' | 'interes' | 'porPagar'): number {
    return this.visibles().reduce((s, v) => s + v[campo], 0);
  }

  estado(e: string): string {
    return textoEstadoVenta(e);
  }
}
