import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../../core/auth.service';
import { Ayuda } from '../../shared/ayuda';

/** Cambio de contraseña para cualquier perfil (por ejemplo, después de recibir una clave temporal). */
@Component({
  selector: 'app-cambiar-clave',
  imports: [FormsModule, Ayuda],
  template: `
    <header class="titulo"><div><h1>Cambiar contraseña</h1><p>Usa una contraseña que no uses en otros sitios</p></div></header>
    <section class="panel angosto">
      <form (ngSubmit)="guardar()">
        <label>Contraseña actual <input type="password" name="actual" [(ngModel)]="actual" required /></label>
        <label>Nueva contraseña <app-ayuda texto="Mín. 8 caracteres, con mayúscula, número y símbolo." /><input type="password" name="nueva" [(ngModel)]="nueva" required /></label>
        <label>Repite la nueva contraseña <input type="password" name="repetir" [(ngModel)]="repetir" required /></label>
        @if (error()) { <div class="alerta error">{{ error() }}</div> }
        @if (ok()) { <div class="alerta ok">Contraseña actualizada.</div> }
        <button class="btn">Guardar</button>
      </form>
    </section>
  `
})
export class CambiarClave {
  private auth = inject(AuthService);
  actual = '';
  nueva = '';
  repetir = '';
  readonly error = signal('');
  readonly ok = signal(false);

  guardar(): void {
    this.error.set('');
    this.ok.set(false);
    if (this.nueva !== this.repetir) {
      this.error.set('Las contraseñas nuevas no coinciden');
      return;
    }
    this.auth.cambiarClave(this.actual, this.nueva).subscribe({
      next: () => { this.ok.set(true); this.actual = ''; this.nueva = ''; this.repetir = ''; },
      error: (e: Error) => this.error.set(e.message)
    });
  }
}
