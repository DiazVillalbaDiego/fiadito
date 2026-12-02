import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { API_URL } from '../../core/config';
import { Item } from '../../core/models';
import { SolesPipe } from '../../core/formato';

/** Pantalla 10: catálogo de productos y servicios con precio contado y crédito. */
@Component({
  selector: 'app-catalogo',
  imports: [RouterLink, SolesPipe],
  template: `
    <header class="titulo">
      <div><h1>Catálogo de productos y servicios</h1><p>{{ visibles().length }} ítems · Categoría: {{ categoria() || 'Todas' }}</p></div>
      <a class="btn" routerLink="/negocio/catalogo/nuevo">+ Nuevo ítem</a>
    </header>
    <div class="chips filtros">
      <button class="chip" [class.activo]="!categoria()" (click)="categoria.set('')">Todas</button>
      @for (k of categorias(); track k) { <button class="chip" [class.activo]="categoria() === k" (click)="categoria.set(k)">{{ k }}</button> }
      <label class="check"><input type="checkbox" [checked]="verBajas()" (change)="verBajas.set(!verBajas()); cargar()" /> Ver dados de baja</label>
    </div>
    <div class="grilla">
      @for (i of visibles(); track i.id) {
        <article class="producto" [class.baja]="i.estado !== 'ACTIVO'">
          <div class="foto">@if (i.imagen) { <img [src]="i.imagen" [alt]="i.nombre" /> } @else { <span>Imagen JPG/PNG ≤ 2 MB</span> }</div>
          <h4>{{ i.nombre }}</h4>
          <small>{{ i.marca }} · {{ i.categoria }} · {{ i.unidad }}</small>
          <div class="precios"><span>Contado <b>{{ i.precioContado | soles }}</b></span><span>Crédito <b>{{ i.precioCredito | soles }}</b></span></div>
          <span class="chip" [class.ok]="i.permiteCuotas">{{ i.permiteCuotas ? 'Fin de mes o cuotas' : 'Solo fin de mes' }}</span>
          <div class="acciones">
            <a [routerLink]="['/negocio/catalogo', i.id]">Editar</a>
            @if (i.estado === 'ACTIVO') { <button class="link peligro" (click)="estado(i, 'BAJA')">Dar de baja</button> }
            @else { <button class="link" (click)="estado(i, 'ACTIVO')">Reactivar</button> }
          </div>
        </article>
      } @empty { <p class="vacio">Aún no tienes productos en tu catálogo.</p> }
    </div>
    @if (error()) { <div class="alerta error">{{ error() }}</div> }
  `
})
export class Catalogo implements OnInit {
  private http = inject(HttpClient);
  readonly items = signal<Item[]>([]);
  readonly categoria = signal('');
  readonly verBajas = signal(false);
  readonly error = signal('');
  readonly categorias = computed(() => [...new Set(this.items().map((i) => i.categoria))].sort());
  readonly visibles = computed(() => this.items().filter((i) => !this.categoria() || i.categoria === this.categoria()));

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.http.get<Item[]>(`${API_URL}/negocio/items`, { params: { todos: this.verBajas() } }).subscribe((i) => this.items.set(i));
  }

  estado(i: Item, estado: string): void {
    this.http.patch(`${API_URL}/negocio/items/${i.id}/estado`, { estado }).subscribe({ next: () => this.cargar(), error: (e: Error) => this.error.set(e.message) });
  }
}
