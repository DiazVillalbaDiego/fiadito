import { Component, OnInit, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { API_URL } from '../../core/config';
import { ConfigTienda } from '../../core/models';
import { Ayuda } from '../../shared/ayuda';

/** Pantalla 09: configuración de la tienda para adaptarla a su rubro. */
@Component({
  selector: 'app-configuracion',
  imports: [FormsModule, Ayuda],
  template: `
    <header class="titulo"><div><h1>Configuración de la tienda</h1><p>Adapta Fiadito al rubro de tu negocio</p></div></header>
    @if (cfg(); as c) {
      <div class="dos-columnas">
        <section class="panel">
          <h3>Datos del negocio</h3>
          <p><b>{{ c.nombre }}</b> · RUC {{ c.ruc }}<br>{{ c.rubro }} · {{ c.direccion }}</p>
          <label>Tipo de ítems <app-ayuda texto="Si vendes productos, servicios o ambos." />
            <select [(ngModel)]="f.tipoItems"><option value="PRODUCTOS">Productos</option><option value="SERVICIOS">Servicios</option><option value="AMBOS">Ambos</option></select>
          </label>
          <label class="check"><input type="checkbox" [(ngModel)]="f.controlaStock" /> Controlar stock <app-ayuda texto="Opcional: no es obligatorio en el trabajo." /></label>
          <h3>Zona de influencia</h3>
          <div class="chips">
            @for (z of c.zonas; track z.id) { <span class="chip">{{ z.nombre }} <button class="x" (click)="quitar('zonas', z.id)">×</button></span> }
          </div>
          <div class="fila"><input [(ngModel)]="nuevaZona" placeholder="Distrito o urbanización" /><button class="btn sec" (click)="agregar('zonas', nuevaZona)">+ Agregar</button></div>
        </section>
        <section class="panel">
          <h3>Catálogo</h3>
          <p class="sub">Categorías</p>
          <div class="chips">
            @for (k of c.categorias; track k.id) { <span class="chip">{{ k.nombre }} <button class="x" (click)="quitar('categorias', k.id)">×</button></span> }
          </div>
          <div class="fila"><input [(ngModel)]="nuevaCategoria" placeholder="Nueva categoría" /><button class="btn sec" (click)="agregar('categorias', nuevaCategoria)">+ Nueva</button></div>
          <p class="sub">Unidades de medida</p>
          <div class="chips">@for (u of c.unidades; track u.id) { <span class="chip">{{ u.nombre }}</span> }</div>
          <div class="fila"><input [(ngModel)]="nuevaUnidad" placeholder="Ej.: sesión" /><button class="btn sec" (click)="agregar('unidades', nuevaUnidad)">+ Agregar</button></div>
          <h3>Valores por defecto para nuevos clientes</h3>
          <div class="fila">
            <label>Moneda <select [(ngModel)]="f.monedaDef"><option value="PEN">Soles (PEN)</option><option value="USD">Dólares (USD)</option></select></label>
            <label>Día de corte <app-ayuda texto="Del 1 al 28; ese día se cierra el ciclo." /><input type="number" min="1" max="28" [(ngModel)]="f.diaCorteDef" /></label>
            <label>Hora de corte <input type="time" [(ngModel)]="f.horaCorteDef" /></label>
            <label>Día de pago <app-ayuda texto="Posterior al día de corte, en el mismo mes." /><input type="number" min="2" max="30" [(ngModel)]="f.diaPagoDef" /></label>
          </div>
          <p class="nota">El día de pago debe ser posterior al día de corte.</p>
          @if (error()) { <div class="alerta error">{{ error() }}</div> }
          @if (ok()) { <div class="alerta ok">Cambios guardados.</div> }
          <button class="btn" (click)="guardar()">Guardar cambios</button>
        </section>
      </div>
    }
  `
})
export class Configuracion implements OnInit {
  private http = inject(HttpClient);
  readonly cfg = signal<ConfigTienda | null>(null);
  readonly error = signal('');
  readonly ok = signal(false);
  f = { tipoItems: 'PRODUCTOS', controlaStock: false, monedaDef: 'PEN', tasaDef: null as number | null, diaCorteDef: 20, horaCorteDef: '23:59', diaPagoDef: 26 };
  nuevaZona = '';
  nuevaCategoria = '';
  nuevaUnidad = '';

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.http.get<ConfigTienda>(`${API_URL}/negocio/config`).subscribe((c) => {
      this.f = { tipoItems: c.tipoItems, controlaStock: c.controlaStock, monedaDef: c.monedaDef, tasaDef: c.tasaDef,
        diaCorteDef: c.diaCorteDef, horaCorteDef: c.horaCorteDef.substring(0, 5), diaPagoDef: c.diaPagoDef };
      this.cfg.set(c);
    });
  }

  agregar(tipo: string, nombre: string): void {
    if (!nombre.trim()) return;
    this.error.set('');
    this.http.post(`${API_URL}/negocio/${tipo}`, { nombre }).subscribe({
      next: () => { this.nuevaZona = ''; this.nuevaCategoria = ''; this.nuevaUnidad = ''; this.cargar(); },
      error: (e: Error) => this.error.set(e.message)
    });
  }

  quitar(tipo: string, id: number): void {
    this.error.set('');
    this.http.delete(`${API_URL}/negocio/${tipo}/${id}`).subscribe({ next: () => this.cargar(), error: (e: Error) => this.error.set(e.message) });
  }

  guardar(): void {
    this.error.set('');
    this.ok.set(false);
    this.http.put<ConfigTienda>(`${API_URL}/negocio/config`, this.f).subscribe({
      next: (c) => { this.cfg.set(c); this.ok.set(true); },
      error: (e: Error) => this.error.set(e.message)
    });
  }
}
