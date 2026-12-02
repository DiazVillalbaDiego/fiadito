import { Component, OnInit, inject, input, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { API_URL } from '../../core/config';
import { RubroResumen, TiendaResumen } from '../../core/models';
import { Ayuda } from '../../shared/ayuda';

/** Pantalla 04: alta o edición de una tienda con su administrador. */
@Component({
  selector: 'app-tienda-form',
  imports: [FormsModule, RouterLink, Ayuda],
  template: `
    <header class="titulo">
      <div><h1>{{ id() ? 'Editar tienda' : 'Nueva tienda' }}</h1><p><a routerLink="/plataforma/tiendas">Tiendas</a> › {{ id() ? 'Editar' : 'Nueva tienda' }}</p></div>
    </header>
    @if (creada(); as c) {
      <section class="panel">
        <div class="alerta ok">Tienda registrada. Entrega estas credenciales al administrador del negocio (también se enviaron a su correo):</div>
        <p><b>Correo:</b> {{ c.adminCorreo }}<br><b>Contraseña temporal:</b> <code>{{ c.claveTemporal }}</code></p>
        <p class="nota">En su primer ingreso debe cambiarla y validar el código de verificación.</p>
        <a class="btn" routerLink="/plataforma/tiendas">Volver a tiendas</a>
      </section>
    } @else {
      <form class="dos-columnas" (ngSubmit)="guardar()">
        <section class="panel">
          <h3>Datos de la tienda</h3>
          <label>RUC <app-ayuda texto="11 dígitos, sin espacios." /><input name="ruc" [(ngModel)]="f.ruc" maxlength="11" required /></label>
          <label>Nombre comercial <app-ayuda texto="Como lo conocen los vecinos." /><input name="nombre" [(ngModel)]="f.nombre" required /></label>
          <label>Rubro <app-ayuda texto="Tipo de negocio; define la unidad sugerida." />
            <select name="rubro" [(ngModel)]="f.idRubro" required>
              @for (r of rubros(); track r.id) { @if (r.estado === 'ACTIVO') { <option [ngValue]="r.id">{{ r.nombre }}</option> } }
            </select>
          </label>
          <label>Dirección <app-ayuda texto="Dirección del local." /><input name="direccion" [(ngModel)]="f.direccion" required /></label>
          <label>Zona de influencia <app-ayuda texto="Distritos o urbanizaciones separados por coma." />
            <input name="zonas" [(ngModel)]="zonasTexto" placeholder="Zárate, Mangomarca, Canto Rey" />
          </label>
        </section>
        <section class="panel">
          <h3>Administrador del negocio (credenciales)</h3>
          <label>Nombre <app-ayuda texto="Dueño o encargado de la tienda." /><input name="adminNombre" [(ngModel)]="f.adminNombre" required /></label>
          <label>Correo <app-ayuda texto="Será su usuario; ahí llega el código de verificación." />
            <input name="adminCorreo" type="email" [(ngModel)]="f.adminCorreo" required [disabled]="!!id()" />
          </label>
          <p class="nota">Se genera una contraseña temporal segura y se envía al correo del administrador. El administrador del negocio entra con su propio login y solo ve los datos de su tienda.</p>
          @if (error()) { <div class="alerta error">{{ error() }}</div> }
          <div class="botones"><a class="btn sec" routerLink="/plataforma/tiendas">Cancelar</a><button class="btn" [disabled]="guardando()">Guardar tienda</button></div>
        </section>
      </form>
    }
  `
})
export class TiendaForm implements OnInit {
  private http = inject(HttpClient);
  private router = inject(Router);
  readonly id = input<string>();
  readonly rubros = signal<RubroResumen[]>([]);
  readonly error = signal('');
  readonly guardando = signal(false);
  readonly creada = signal<{ adminCorreo: string; claveTemporal: string } | null>(null);
  f = { ruc: '', nombre: '', idRubro: null as number | null, direccion: '', adminNombre: '', adminCorreo: '' };
  zonasTexto = '';

  ngOnInit(): void {
    this.http.get<RubroResumen[]>(`${API_URL}/plataforma/rubros`).subscribe((r) => this.rubros.set(r));
    if (this.id()) {
      this.http.get<TiendaResumen[]>(`${API_URL}/plataforma/tiendas`).subscribe((ts) => {
        const t = ts.find((x) => x.id === Number(this.id()));
        if (t) {
          this.f = { ruc: t.ruc, nombre: t.nombre, idRubro: t.idRubro, direccion: t.direccion, adminNombre: t.adminNombre, adminCorreo: t.adminCorreo };
          this.zonasTexto = t.zonas.join(', ');
          this.rubros.update((r) => [...r]);
        }
      });
    }
  }

  guardar(): void {
    this.error.set('');
    this.guardando.set(true);
    const body = { ...this.f, distritos: this.zonasTexto.split(',').map((z) => z.trim()).filter((z) => z) };
    const peticion = this.id()
      ? this.http.put(`${API_URL}/plataforma/tiendas/${this.id()}`, body)
      : this.http.post<{ adminCorreo: string; claveTemporal: string }>(`${API_URL}/plataforma/tiendas`, body);
    peticion.subscribe({
      next: (r) => {
        if (this.id()) this.router.navigate(['/plataforma/tiendas']);
        else this.creada.set(r as { adminCorreo: string; claveTemporal: string });
      },
      error: (e: Error) => { this.error.set(e.message); this.guardando.set(false); }
    });
  }
}
