import { Component, OnInit, inject, input, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { API_URL } from '../../core/config';
import { ConfigTienda, Item } from '../../core/models';
import { Ayuda } from '../../shared/ayuda';

/** Pantalla 11: alta o edición de un producto o servicio. */
@Component({
  selector: 'app-item-form',
  imports: [FormsModule, RouterLink, Ayuda],
  template: `
    <header class="titulo"><div><h1>{{ id() ? 'Editar ítem' : 'Nuevo producto o servicio' }}</h1><p><a routerLink="/negocio/catalogo">Catálogo</a> › {{ id() ? 'Editar' : 'Nuevo' }}</p></div></header>
    @if (cfg(); as c) {
      <form class="dos-columnas" (ngSubmit)="guardar()">
        <section class="panel">
          <h3>Datos del ítem</h3>
          <div class="fila">
            <label class="check"><input type="radio" name="tipo" value="PRODUCTO" [(ngModel)]="f.tipo" /> Producto</label>
            <label class="check"><input type="radio" name="tipo" value="SERVICIO" [(ngModel)]="f.tipo" /> Servicio</label>
          </div>
          <label>Nombre <app-ayuda texto="Como aparecerá en la venta." /><input name="nombre" [(ngModel)]="f.nombre" required /></label>
          <div class="fila">
            <label>Marca <input name="marca" [(ngModel)]="f.marca" /></label>
            <label>Proveedor <app-ayuda texto="Opcional." /><input name="proveedor" [(ngModel)]="f.proveedor" /></label>
          </div>
          <label>Descripción <textarea name="descripcion" [(ngModel)]="f.descripcion" rows="2"></textarea></label>
          <div class="fila">
            <label>Categoría <select name="cat" [(ngModel)]="f.idCategoria" required>@for (k of c.categorias; track k.id) { <option [ngValue]="k.id">{{ k.nombre }}</option> }</select></label>
            <label>Unidad de medida <select name="uni" [(ngModel)]="f.idUnidad" required>@for (u of c.unidades; track u.id) { <option [ngValue]="u.id">{{ u.nombre }}</option> }</select></label>
          </div>
          <label>Imagen <app-ayuda texto="JPG o PNG de hasta 2 MB." />
            <input type="file" accept="image/png,image/jpeg" (change)="leerImagen($event)" />
          </label>
          @if (imagen()) { <img class="previa" [src]="imagen()" alt="Vista previa" /> }
        </section>
        <section class="panel">
          <h3>Precios y forma de pago</h3>
          <div class="fila">
            <label>Precio contado (S/) <app-ayuda texto="Precio si paga en el momento." /><input type="number" step="0.01" name="pc" [(ngModel)]="f.precioContado" required /></label>
            <label>Precio de lista – crédito (S/) <app-ayuda texto="Precio si se lo fían; no puede ser menor al contado." /><input type="number" step="0.01" name="pl" [(ngModel)]="f.precioCredito" required /></label>
          </div>
          <label class="check"><input type="checkbox" checked disabled /> Se puede pagar en un solo pago a fin de mes</label>
          <label class="check"><input type="checkbox" name="cuotas" [(ngModel)]="f.permiteCuotas" /> Se puede pagar en cuotas (método francés)</label>
          @if (c.controlaStock) { <label>Stock <input type="number" min="0" name="stock" [(ngModel)]="f.stock" /></label> }
          <p class="nota">El precio crédito no puede ser menor que el precio contado.</p>
          @if (error()) { <div class="alerta error">{{ error() }}</div> }
          <div class="botones"><a class="btn sec" routerLink="/negocio/catalogo">Cancelar</a><button class="btn" [disabled]="guardando()">Guardar</button></div>
        </section>
      </form>
    }
  `
})
export class ItemForm implements OnInit {
  private http = inject(HttpClient);
  private router = inject(Router);
  readonly id = input<string>();
  readonly cfg = signal<ConfigTienda | null>(null);
  readonly imagen = signal<string | null>(null);
  readonly error = signal('');
  readonly guardando = signal(false);
  f = { tipo: 'PRODUCTO', nombre: '', marca: '', proveedor: '', descripcion: '', idCategoria: null as number | null,
    idUnidad: null as number | null, precioContado: null as number | null, precioCredito: null as number | null,
    permiteCuotas: false, stock: null as number | null };

  ngOnInit(): void {
    this.http.get<ConfigTienda>(`${API_URL}/negocio/config`).subscribe((c) => {
      if (this.id()) {
        this.http.get<Item[]>(`${API_URL}/negocio/items`, { params: { todos: true } }).subscribe((items) => {
          const i = items.find((x) => x.id === Number(this.id()));
          if (i) {
            this.f = { tipo: i.tipo, nombre: i.nombre, marca: i.marca ?? '', proveedor: i.proveedor ?? '', descripcion: i.descripcion ?? '',
              idCategoria: i.idCategoria, idUnidad: i.idUnidad, precioContado: i.precioContado, precioCredito: i.precioCredito,
              permiteCuotas: i.permiteCuotas, stock: i.stock };
            this.imagen.set(i.imagen);
          }
          this.cfg.set(c);
        });
      } else {
        this.cfg.set(c);
      }
    });
  }

  leerImagen(ev: Event): void {
    const archivo = (ev.target as HTMLInputElement).files?.[0];
    if (!archivo) return;
    if (archivo.size > 2 * 1024 * 1024) {
      this.error.set('La imagen debe pesar como máximo 2 MB');
      return;
    }
    const lector = new FileReader();
    lector.onload = () => this.imagen.set(lector.result as string);
    lector.readAsDataURL(archivo);
  }

  guardar(): void {
    this.error.set('');
    this.guardando.set(true);
    const body = { ...this.f, imagen: this.imagen() };
    const peticion = this.id() ? this.http.put(`${API_URL}/negocio/items/${this.id()}`, body) : this.http.post(`${API_URL}/negocio/items`, body);
    peticion.subscribe({
      next: () => this.router.navigate(['/negocio/catalogo']),
      error: (e: Error) => { this.error.set(e.message); this.guardando.set(false); }
    });
  }
}
