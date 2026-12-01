import { Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { LoginPaso1 } from '../../core/models';

/** Pantalla 02: código de 6 dígitos enviado al correo (segundo factor). */
@Component({
  selector: 'app-verificar',
  imports: [FormsModule],
  template: `
    <div class="login">
      <section class="login-marca">
        <div class="marca grande"><span class="logo">F</span> Fiadito</div>
        <h1>El cuaderno de fiados de tu barrio, ahora digital.</h1>
      </section>
      <section class="login-form">
        <form (ngSubmit)="verificar()" class="tarjeta">
          <h2>Verifica tu identidad</h2>
          <p class="sub">Enviamos un código de 6 dígitos a {{ paso()?.correoEnmascarado }}</p>
          @if (paso()?.codigoDev) {
            <div class="alerta info">Modo demostración: el código es <b>{{ paso()?.codigoDev }}</b></div>
          }
          <input class="codigo" name="codigo" [(ngModel)]="codigo" maxlength="6" inputmode="numeric" required placeholder="••••••" />
          <p class="sub">El código vence en {{ restante() }}</p>
          @if (error()) { <div class="alerta error">{{ error() }}</div> }
          <button class="btn" [disabled]="cargando()">Verificar</button>
          <button type="button" class="link" (click)="reenviar()">¿No llegó? Reenviar código</button>
          <button type="button" class="link" (click)="volver()">Volver al inicio de sesión</button>
        </form>
      </section>
    </div>
  `
})
export class Verificar implements OnInit, OnDestroy {
  private auth = inject(AuthService);
  private router = inject(Router);
  codigo = '';
  readonly paso = signal<LoginPaso1 | null>(null);
  readonly error = signal('');
  readonly cargando = signal(false);
  readonly restante = signal('');
  private vence = 0;
  private reloj: ReturnType<typeof setInterval> | null = null;

  ngOnInit(): void {
    const texto = sessionStorage.getItem('fiadito.mfa');
    if (!texto) {
      this.router.navigate(['/login']);
      return;
    }
    this.iniciar(JSON.parse(texto) as LoginPaso1);
    this.reloj = setInterval(() => this.actualizar(), 1000);
  }

  ngOnDestroy(): void {
    if (this.reloj) clearInterval(this.reloj);
  }

  private iniciar(p: LoginPaso1): void {
    this.paso.set(p);
    this.vence = Date.now() + p.minutos * 60_000;
    this.actualizar();
  }

  private actualizar(): void {
    const s = Math.max(0, Math.floor((this.vence - Date.now()) / 1000));
    this.restante.set(`${String(Math.floor(s / 60)).padStart(2, '0')}:${String(s % 60).padStart(2, '0')}`);
  }

  verificar(): void {
    const p = this.paso();
    if (!p) return;
    this.error.set('');
    this.cargando.set(true);
    this.auth.verificar(p.correo, this.codigo).subscribe({
      next: () => {
        sessionStorage.removeItem('fiadito.mfa');
        this.router.navigateByUrl(this.auth.inicio());
      },
      error: (e: Error) => { this.error.set(e.message); this.cargando.set(false); }
    });
  }

  reenviar(): void {
    const p = this.paso();
    if (!p) return;
    this.auth.reenviar(p.correo).subscribe({
      next: (r) => { sessionStorage.setItem('fiadito.mfa', JSON.stringify(r)); this.iniciar(r); },
      error: (e: Error) => this.error.set(e.message)
    });
  }

  volver(): void {
    sessionStorage.removeItem('fiadito.mfa');
    this.router.navigate(['/login']);
  }
}
