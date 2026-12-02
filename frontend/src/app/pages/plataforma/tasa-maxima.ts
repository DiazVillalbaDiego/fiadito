import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { API_URL } from '../../core/config';
import { Parametro } from '../../core/models';
import { FechaPipe, PctPipe } from '../../core/formato';
import { Ayuda } from '../../shared/ayuda';

/** Pantalla 06: tasa máxima del BCRP por periodo (tope que se valida al registrar clientes). */
@Component({
  selector: 'app-tasa-maxima',
  imports: [FormsModule, FechaPipe, PctPipe, Ayuda],
  template: `
    <header class="titulo"><div><h1>Tasa máxima BCRP</h1><p>Tope legal que Fiadito valida al registrar la tasa de cada cliente</p></div></header>
    @if (vigente(); as v) {
      <div class="tarjetas">
        <div class="kpi"><span>Compensatoria máx. soles</span><b>{{ v.tasaMaxPen | pct }}</b><small>TEA · {{ v.vigenciaDesde | fecha }} – {{ v.vigenciaHasta | fecha }}</small></div>
        <div class="kpi"><span>Compensatoria máx. dólares</span><b>{{ v.tasaMaxUsd | pct }}</b><small>TEA</small></div>
        <div class="kpi"><span>Moratoria máx. soles</span><b>{{ v.moratoriaMaxPen | pct }}</b><small>15% de la compensatoria</small></div>
        <div class="kpi"><span>Moratoria máx. dólares</span><b>{{ v.moratoriaMaxUsd | pct }}</b><small>15% de la compensatoria</small></div>
      </div>
    }
    <section class="panel">
      <h3>Periodos registrados</h3>
      <table>
        <thead><tr><th>Vigencia</th><th>Soles</th><th>Dólares</th><th>Fuente</th><th>Estado</th></tr></thead>
        <tbody>
          @for (p of lista(); track p.id) {
            <tr><td>{{ p.vigenciaDesde | fecha }} – {{ p.vigenciaHasta | fecha }}</td><td>{{ p.tasaMaxPen | pct }}</td><td>{{ p.tasaMaxUsd | pct }}</td>
              <td>{{ p.fuente }}</td><td><span class="chip" [class.ok]="p.vigente">{{ p.vigente ? 'Vigente' : 'Historial' }}</span></td></tr>
          }
        </tbody>
      </table>
      <p class="nota">Los periodos anteriores quedan guardados como historial.</p>
    </section>
    <section class="panel">
      <h3>Registrar nuevo periodo</h3>
      <form class="fila" (ngSubmit)="guardar()">
        <label>TEA máx. soles (%) <app-ayuda texto="Ej.: 114.68 (nota informativa del BCRP)." /><input type="number" step="0.01" name="pen" [(ngModel)]="pen" required /></label>
        <label>TEA máx. dólares (%) <app-ayuda texto="Ej.: 103.14." /><input type="number" step="0.01" name="usd" [(ngModel)]="usd" required /></label>
        <label>Desde <input type="date" name="desde" [(ngModel)]="desde" required /></label>
        <label>Hasta <input type="date" name="hasta" [(ngModel)]="hasta" required /></label>
        <label>Fuente <input name="fuente" [(ngModel)]="fuente" placeholder="Nota informativa BCRP" /></label>
        <button class="btn">Registrar</button>
      </form>
      @if (error()) { <div class="alerta error">{{ error() }}</div> }
      <p class="nota">Al guardar, ningún cliente nuevo podrá tener una tasa mayor a este tope (Circular N° 0008-2021-BCRP).</p>
    </section>
  `
})
export class TasaMaxima implements OnInit {
  private http = inject(HttpClient);
  readonly lista = signal<Parametro[]>([]);
  readonly vigente = computed(() => this.lista().find((p) => p.vigente) ?? this.lista()[0] ?? null);
  readonly error = signal('');
  pen: number | null = null;
  usd: number | null = null;
  desde = '';
  hasta = '';
  fuente = '';

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.http.get<Parametro[]>(`${API_URL}/plataforma/parametros`).subscribe((p) => this.lista.set(p));
  }

  guardar(): void {
    this.error.set('');
    const body = { tasaMaxPen: (this.pen ?? 0) / 100, tasaMaxUsd: (this.usd ?? 0) / 100, vigenciaDesde: this.desde, vigenciaHasta: this.hasta, fuente: this.fuente };
    this.http.post(`${API_URL}/plataforma/parametros`, body).subscribe({ next: () => this.cargar(), error: (e: Error) => this.error.set(e.message) });
  }
}
