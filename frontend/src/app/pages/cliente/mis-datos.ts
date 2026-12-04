import { Component, OnInit, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { API_URL } from '../../core/config';
import { ClienteDetalle } from '../../core/models';
import { FechaPipe, SolesPipe } from '../../core/formato';
import { Dni } from '../../shared/dni';

/** Pantalla 24: datos del cliente y condiciones que aceptó (solo consulta). */
@Component({
  selector: 'app-mis-datos',
  imports: [RouterLink, FechaPipe, SolesPipe, Dni],
  template: `
    <header class="titulo"><div><h1>Mis datos</h1><p>Lo que la tienda registró y las condiciones que aceptaste</p></div></header>
    @if (d(); as d) {
      <div class="dos-columnas">
        <section class="panel">
          <h3>Datos personales</h3>
          <dl class="datos">
            <dt>Nombres</dt><dd>{{ d.nombres }}</dd><dt>DNI</dt><dd><app-dni [dni]="d.dni" /></dd><dt>Teléfono</dt><dd>{{ d.telefono }}</dd>
            <dt>Correo</dt><dd>{{ d.correo }}</dd><dt>Dirección</dt><dd>{{ d.direccion }}, {{ d.distrito }}</dd>
          </dl>
          <p class="nota">Si algún dato está mal, pídele a la tienda que lo corrija.</p>
          <h3>Seguridad</h3>
          <a class="btn sec" routerLink="/cuenta/clave">Cambiar contraseña</a>
        </section>
        <section class="panel">
          <h3>Condiciones de crédito pactadas</h3>
          <dl class="datos">
            <dt>Tasa</dt><dd>{{ d.condicion.tasaTexto }} ({{ d.condicion.teaTexto }})</dd>
            <dt>Tasa moratoria</dt><dd>{{ d.condicion.tasaMorTexto }}</dd>
            <dt>Moneda</dt><dd>{{ d.condicion.moneda === 'USD' ? 'Dólares (USD)' : 'Soles (PEN)' }}</dd>
            <dt>Límite de crédito</dt><dd>{{ d.condicion.limiteCredito | soles: d.condicion.moneda }}</dd>
            <dt>Máximo de cuotas</dt><dd>{{ d.condicion.maxMeses }} meses</dd>
            <dt>Fecha de corte</dt><dd>día {{ d.condicion.diaCorte }} de cada mes, {{ d.condicion.horaCorte.substring(0, 5) }}</dd>
            <dt>Fecha de pago</dt><dd>día {{ d.condicion.diaPago }} de cada mes</dd>
          </dl>
          <h3>Privacidad</h3>
          <dl class="datos">
            <dt>Tratamiento de datos</dt><dd>{{ d.consentimiento.tratamiento ? '✓ ' + (d.consentimiento.tratamiento | fecha: true) : 'Pendiente' }}</dd>
            <dt>Seguridad y confidencialidad</dt><dd>{{ d.consentimiento.confidencialidad ? '✓ ' + (d.consentimiento.confidencialidad | fecha: true) : 'Pendiente' }}</dd>
            <dt>Almacenamiento</dt><dd>{{ d.consentimiento.almacenamiento ? '✓ ' + (d.consentimiento.almacenamiento | fecha: true) : 'Pendiente' }}</dd>
          </dl>
          <p class="nota">Registrado en la tienda el {{ d.fechaConsentimiento | fecha: true }} (Ley N° 29733).</p>
        </section>
      </div>
    }
  `
})
export class MisDatos implements OnInit {
  private http = inject(HttpClient);
  readonly d = signal<ClienteDetalle | null>(null);

  ngOnInit(): void {
    this.http.get<ClienteDetalle>(`${API_URL}/portal/mis-datos`).subscribe((d) => this.d.set(d));
  }
}
