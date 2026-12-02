import { Component, OnInit, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { API_URL } from '../../core/config';
import { RubroResumen } from '../../core/models';
import { Ayuda } from '../../shared/ayuda';

/** Pantalla 05: tipos de negocio que pueden registrarse. */
@Component({
  selector: 'app-rubros',
  imports: [FormsModule, Ayuda],
  template: `
    <header class="titulo"><div><h1>Rubros</h1><p>Tipos de negocio que pueden registrarse en Fiadito</p></div></header>
    <section class="panel">
      <table>
        <thead><tr><th>Rubro</th><th>Unidad sugerida</th><th>Tiendas</th><th>Estado</th><th></th></tr></thead>
        <tbody>
          @for (r of rubros(); track r.id) {
            <tr><td><b>{{ r.nombre }}</b></td><td>{{ r.unidadSugerida }}</td><td>{{ r.tiendas }}</td>
              <td><span class="chip" [class.ok]="r.estado === 'ACTIVO'">{{ r.estado === 'ACTIVO' ? 'Activo' : 'De baja' }}</span></td>
              <td>@if (r.estado === 'ACTIVO') { <button class="link peligro" (click)="cambiar(r, 'BAJA')">Dar de baja</button> } @else { <button class="link" (click)="cambiar(r, 'ACTIVO')">Reactivar</button> }</td></tr>
          }
        </tbody>
      </table>
      <form class="fila" (ngSubmit)="crear()">
        <label>Nuevo rubro <app-ayuda texto="Por ejemplo: farmacia, ferretería." /><input name="nombre" [(ngModel)]="nombre" required /></label>
        <label>Unidad sugerida <app-ayuda texto="unidad, kg, sesión…" /><input name="unidad" [(ngModel)]="unidad" /></label>
        <button class="btn">Agregar rubro</button>
      </form>
      @if (error()) { <div class="alerta error">{{ error() }}</div> }
      <p class="nota">Un rubro solo se puede dar de baja si no tiene tiendas activas.</p>
    </section>
  `
})
export class Rubros implements OnInit {
  private http = inject(HttpClient);
  readonly rubros = signal<RubroResumen[]>([]);
  readonly error = signal('');
  nombre = '';
  unidad = '';

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.http.get<RubroResumen[]>(`${API_URL}/plataforma/rubros`).subscribe((r) => this.rubros.set(r));
  }

  crear(): void {
    this.error.set('');
    this.http.post(`${API_URL}/plataforma/rubros`, { nombre: this.nombre, unidadSugerida: this.unidad }).subscribe({
      next: () => { this.nombre = ''; this.unidad = ''; this.cargar(); },
      error: (e: Error) => this.error.set(e.message)
    });
  }

  cambiar(r: RubroResumen, estado: string): void {
    this.error.set('');
    this.http.patch(`${API_URL}/plataforma/rubros/${r.id}/estado`, { estado }).subscribe({ next: () => this.cargar(), error: (e: Error) => this.error.set(e.message) });
  }
}
