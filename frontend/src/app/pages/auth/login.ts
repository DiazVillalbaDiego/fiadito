import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { AuthService } from '../../core/auth.service';

/** Pantalla 01: inicio de sesión con correo, contraseña y captcha. */
@Component({
  selector: 'app-login',
  imports: [FormsModule],
  template: `
    <div class="login">
      <section class="login-marca">
        <div class="marca grande"><span class="logo">F</span> Fiadito</div>
        <h1>El cuaderno de fiados de tu barrio, ahora digital.</h1>
        <p>Bodegas, pollerías, panaderías, peluquerías y más: cada tienda lleva la cuenta de sus vecinos, con su tasa pactada, fecha de corte y fecha de pago.</p>
      </section>
      <section class="login-form">
        <form (ngSubmit)="ingresar()" class="tarjeta">
          <h2>Iniciar sesión</h2>
          <p class="sub">Ingresa con tu correo y contraseña.</p>
          @if (aviso()) { <div class="alerta info">{{ aviso() }}</div> }
          <label>Correo electrónico
            <input type="email" name="correo" [(ngModel)]="correo" required autocomplete="username" />
          </label>
          <label>Contraseña
            <input type="password" name="clave" [(ngModel)]="clave" required autocomplete="current-password" />
            <small>Mín. 8 caracteres, con mayúscula, número y símbolo.</small>
          </label>
          <label>Verificación: {{ pregunta() || 'cargando…' }}
            <div class="fila">
              <input name="captcha" [(ngModel)]="respuesta" inputmode="numeric" required placeholder="Respuesta" />
              <button type="button" class="btn sec" (click)="nuevoCaptcha()" title="Otra pregunta">↻</button>
            </div>
            <small>No soy un robot (captcha)</small>
          </label>
          @if (error()) { <div class="alerta error">{{ error() }}</div> }
          <button class="btn" [disabled]="cargando()">{{ cargando() ? 'Ingresando…' : 'Ingresar' }}</button>
          <p class="nota">Si olvidaste tu contraseña, pídele al administrador de tu tienda que te asigne una nueva.</p>
          <p class="nota">Por seguridad, la cuenta se bloquea después de 5 intentos fallidos.</p>
        </form>
      </section>
    </div>
  `
})
export class Login implements OnInit {
  private auth = inject(AuthService);
  private router = inject(Router);
  private route = inject(ActivatedRoute);

  correo = '';
  clave = '';
  respuesta = '';
  private captchaToken = '';
  readonly pregunta = signal('');
  readonly error = signal('');
  readonly aviso = signal('');
  readonly cargando = signal(false);

  ngOnInit(): void {
    const motivo = this.route.snapshot.queryParamMap.get('motivo');
    if (motivo === 'inactividad') this.aviso.set('Cerramos tu sesión por 15 minutos de inactividad.');
    if (motivo === 'expirada') this.aviso.set('Tu sesión terminó. Vuelve a iniciar sesión.');
    this.nuevoCaptcha();
  }

  nuevoCaptcha(): void {
    this.respuesta = '';
    this.auth.captcha().subscribe({
      next: (c) => { this.captchaToken = c.token; this.pregunta.set(c.pregunta); },
      error: (e: Error) => this.error.set(e.message)
    });
  }

  ingresar(): void {
    this.error.set('');
    this.cargando.set(true);
    this.auth.login({ correo: this.correo, clave: this.clave, captchaToken: this.captchaToken, captchaRespuesta: this.respuesta })
      .subscribe({
        next: (r) => {
          sessionStorage.setItem('fiadito.mfa', JSON.stringify(r));
          this.router.navigate(['/verificar']);
        },
        error: (e: Error) => {
          this.error.set(e.message);
          this.cargando.set(false);
          this.nuevoCaptcha();
        }
      });
  }
}
