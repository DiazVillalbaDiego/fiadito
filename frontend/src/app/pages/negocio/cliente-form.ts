import { Component, OnInit, inject, input, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { API_URL } from '../../core/config';
import { ClienteDetalle, ClienteGuardado, Consentimiento, ConfigTienda, Parametro } from '../../core/models';
import { FechaPipe, PERIODOS, PctPipe, teaDe } from '../../core/formato';
import { Ayuda } from '../../shared/ayuda';

/** Pantalla 13: registrar o editar un cliente con sus condiciones de crédito y su consentimiento. */
@Component({
  selector: 'app-cliente-form',
  imports: [FormsModule, RouterLink, FechaPipe, PctPipe, Ayuda],
  template: `
    <header class="titulo"><div><h1>{{ id() ? 'Editar cliente' : 'Registrar cliente' }}</h1><p>Datos generales y condiciones de crédito pactadas</p></div></header>
    @if (guardado(); as g) {
      <section class="panel">
        <div class="alerta ok">Cliente guardado.</div>
        @if (g.claveTemporal) { <p>Acceso del cliente: <b>{{ g.accesoCorreo }}</b> · contraseña temporal <code>{{ g.claveTemporal }}</code> (también se envió a su correo).</p> }
        <a class="btn" [routerLink]="['/negocio/clientes', g.id]">Ver cliente</a>
      </section>
    } @else if (listo()) {
      <form class="dos-columnas" (ngSubmit)="guardar()">
        <section class="panel">
          <h3>Datos generales</h3>
          <div class="fila">
            <label>DNI <app-ayuda texto="8 dígitos; único en tu tienda. Se oculta para que no se lea en pantalla." />
              <span class="campo-dni">
                <input name="dni" [type]="verDni() ? 'text' : 'password'" [(ngModel)]="f.dni" maxlength="8" inputmode="numeric" autocomplete="off" required />
                <button type="button" class="ojo" (click)="verDni.set(!verDni())" [title]="verDni() ? 'Ocultar DNI' : 'Mostrar DNI'">{{ verDni() ? '🙈' : '👁' }}</button>
              </span>
            </label>
            <label>Teléfono <app-ayuda texto="Celular para avisarle su fecha de pago." /><input name="tel" [(ngModel)]="f.telefono" /></label>
          </div>
          <label>Nombres y apellidos <app-ayuda texto="Como figura en su DNI." /><input name="nombres" [(ngModel)]="f.nombres" required /></label>
          <label>Correo electrónico <app-ayuda texto="Necesario si le darás acceso para consultar su deuda." /><input name="correo" type="email" [(ngModel)]="f.correo" /></label>
          <div class="fila">
            <label>Dirección <app-ayuda texto="Calle y número." /><input name="dir" [(ngModel)]="f.direccion" required /></label>
            <label>Distrito <app-ayuda texto="Debe estar en la zona de influencia de tu tienda." />
              <select name="distrito" [(ngModel)]="f.distrito" required>@for (z of zonas(); track z) { <option [value]="z">{{ z }}</option> }</select>
            </label>
          </div>
          <h3>Consentimiento (Ley N° 29733) <app-ayuda texto="Las tres casillas son obligatorias; se guarda la fecha en que se marcó cada una." /></h3>
          <div class="consentimientos">
            <label class="check"><input type="checkbox" name="tratamiento" [(ngModel)]="f.aceptaTratamiento" /> Autorizo el tratamiento de mis datos personales para llevar la cuenta de mis compras al crédito.
              @if (consentimiento()?.tratamiento; as fch) { <small>({{ fch | fecha: true }})</small> }</label>
            <label class="check"><input type="checkbox" name="confidencialidad" [(ngModel)]="f.aceptaConfidencialidad" /> He leído y acepto la Política de Seguridad y Confidencialidad de la Información Personal.
              @if (consentimiento()?.confidencialidad; as fch) { <small>({{ fch | fecha: true }})</small> }</label>
            <label class="check"><input type="checkbox" name="almacenamiento" [(ngModel)]="f.aceptaAlmacenamiento" /> Autorizo el almacenamiento de mis datos mientras tenga crédito en la tienda.
              @if (consentimiento()?.almacenamiento; as fch) { <small>({{ fch | fecha: true }})</small> }</label>
          </div>
          <details><summary>Ver política completa →</summary>
            <p class="nota">Fiadito guarda tus datos (nombre, DNI, teléfono, correo y dirección) solo para llevar la cuenta de tus compras al crédito en esta tienda. Nadie fuera de la tienda los ve, viajan cifrados (HTTPS) y puedes pedir que se corrijan o eliminen cuando no tengas deuda (Ley N° 29733 y D.S. N° 016-2024-JUS).</p>
          </details>
          <label class="check"><input type="checkbox" name="acceso" [(ngModel)]="f.crearAcceso" /> Darle acceso al cliente para consultar su deuda <app-ayuda texto="Se crea su usuario con una contraseña temporal." /></label>
        </section>
        <section class="panel">
          <h3>Condiciones de crédito</h3>
          <div class="fila">
            <label>Tipo de tasa <app-ayuda texto="Nominal: se capitaliza; efectiva: ya incluye la capitalización." />
              <select name="tt" [(ngModel)]="f.tipoTasa"><option value="NOMINAL">Nominal</option><option value="EFECTIVA">Efectiva</option></select></label>
            <label>Valor de la tasa (%) <app-ayuda texto="Tasa nominal: tasa que se capitaliza; indique cada cuánto en «Capitalización»." /><input type="number" step="0.0000001" name="vt" [(ngModel)]="f.valorTasa" required /></label>
          </div>
          <div class="fila">
            <label>Periodo de la tasa <app-ayuda texto="Año de 360 días y mes de 30." /><select name="pt" [(ngModel)]="f.periodoTasa">@for (p of periodos; track p.valor) { <option [value]="p.valor">{{ p.texto }}</option> }</select></label>
            @if (f.tipoTasa === 'NOMINAL') {
              <label>Capitalización <app-ayuda texto="Cada cuánto se suman los intereses." /><select name="cap" [(ngModel)]="f.capitalizacion">@for (p of periodos; track p.valor) { <option [value]="p.valor">{{ p.texto }}</option> }</select></label>
            }
          </div>
          <div class="fila">
            <label>Tasa moratoria (%) <app-ayuda texto="Se cobra además de la compensatoria por cada día de atraso." /><input type="number" step="0.0000001" name="vm" [(ngModel)]="f.valorTasaMor" required /></label>
            <label>Tipo y periodo <select name="tm" [(ngModel)]="f.tipoTasaMor"><option value="EFECTIVA">Efectiva</option><option value="NOMINAL">Nominal</option></select></label>
            <label>&nbsp;<select name="pm" [(ngModel)]="f.periodoTasaMor">@for (p of periodos; track p.valor) { <option [value]="p.valor">{{ p.texto }}</option> }</select></label>
            @if (f.tipoTasaMor === 'NOMINAL') { <label>Cap. <select name="cm" [(ngModel)]="f.capitalizacionMor">@for (p of periodos; track p.valor) { <option [value]="p.valor">{{ p.texto }}</option> }</select></label> }
          </div>
          <div class="fila">
            <label>Moneda <app-ayuda texto="Moneda del crédito." /><select name="mon" [(ngModel)]="f.moneda"><option value="PEN">PEN – Soles</option><option value="USD">USD – Dólares</option></select></label>
            <label>Límite de crédito <app-ayuda texto="Deuda máxima; no se aceptan ventas que lo pasen." /><input type="number" step="0.01" name="lim" [(ngModel)]="f.limiteCredito" required /></label>
            <label>Máx. meses <app-ayuda texto="Máximo de cuotas para compras en cuotas (1 a 12)." /><input type="number" min="1" max="12" name="mm" [(ngModel)]="f.maxMeses" required /></label>
          </div>
          <div class="fila">
            <label>Día de corte <app-ayuda texto="Del 1 al 28. Ese día a las 23:59 se cierra el ciclo." /><input type="number" min="1" max="28" name="dc" [(ngModel)]="f.diaCorte" required /></label>
            <label>Día de pago <app-ayuda texto="Día del mes en que se compromete a pagar; posterior al corte." /><input type="number" min="2" max="30" name="dp" [(ngModel)]="f.diaPago" required /></label>
          </div>
          @if (teaActual() !== null) {
            <div class="alerta" [class.ok]="dentroTope()" [class.error]="!dentroTope()">
              {{ dentroTope() ? '✓' : '✗' }} Equivale a una TEA de {{ teaActual() | pct }}, {{ dentroTope() ? 'menor' : 'MAYOR' }} que la tasa máxima BCRP en {{ f.moneda === 'USD' ? 'dólares' : 'soles' }} ({{ tope() | pct }}).
            </div>
          }
          @if (error()) { <div class="alerta error">{{ error() }}</div> }
          <div class="botones"><a class="btn sec" routerLink="/negocio/clientes">Cancelar</a><button class="btn" [disabled]="guardando() || !consienteTodo()">{{ id() ? 'Guardar cambios' : 'Registrar cliente' }}</button></div>
          @if (!consienteTodo()) { <p class="nota">Marca las tres casillas de consentimiento para guardar.</p> }
        </section>
      </form>
    }
  `
})
export class ClienteForm implements OnInit {
  private http = inject(HttpClient);
  private router = inject(Router);
  readonly id = input<string>();
  readonly periodos = PERIODOS;
  readonly zonas = signal<string[]>([]);
  readonly parametro = signal<Parametro | null>(null);
  readonly listo = signal(false);
  readonly error = signal('');
  readonly guardando = signal(false);
  readonly guardado = signal<ClienteGuardado | null>(null);
  readonly consentimiento = signal<Consentimiento | null>(null);
  readonly verDni = signal(false);
  f = {
    dni: '', nombres: '', telefono: '', correo: '', direccion: '', distrito: '',
    aceptaTratamiento: false, aceptaConfidencialidad: false, aceptaAlmacenamiento: false,
    tipoTasa: 'EFECTIVA', valorTasa: null as number | null, periodoTasa: 'ANUAL', capitalizacion: 'DIARIA',
    tipoTasaMor: 'EFECTIVA', valorTasaMor: 15 as number | null, periodoTasaMor: 'ANUAL', capitalizacionMor: 'DIARIA',
    moneda: 'PEN', limiteCredito: null as number | null, maxMeses: 6, diaCorte: 20, diaPago: 26, crearAcceso: false
  };

  teaActual(): number | null {
    return teaDe(this.f.tipoTasa, this.f.valorTasa, this.f.periodoTasa, this.f.capitalizacion);
  }

  consienteTodo(): boolean {
    return this.f.aceptaTratamiento && this.f.aceptaConfidencialidad && this.f.aceptaAlmacenamiento;
  }

  tope(): number {
    const p = this.parametro();
    return p ? (this.f.moneda === 'USD' ? p.tasaMaxUsd : p.tasaMaxPen) : 0;
  }

  dentroTope(): boolean {
    const t = this.teaActual();
    return t !== null && t <= this.tope() + 1e-9;
  }

  ngOnInit(): void {
    this.http.get<Parametro>(`${API_URL}/parametros/vigente`).subscribe((p) => this.parametro.set(p));
    this.http.get<ConfigTienda>(`${API_URL}/negocio/config`).subscribe((c) => {
      this.zonas.set(c.zonas.map((z) => z.nombre));
      if (this.id()) {
        this.http.get<ClienteDetalle>(`${API_URL}/negocio/clientes/${this.id()}`).subscribe((d) => {
          const k = d.condicion;
          const con = d.consentimiento;
          this.consentimiento.set(con);
          this.f = {
            dni: d.dni, nombres: d.nombres, telefono: d.telefono ?? '', correo: d.correo ?? '', direccion: d.direccion,
            distrito: d.distrito, aceptaTratamiento: !!con.tratamiento, aceptaConfidencialidad: !!con.confidencialidad,
            aceptaAlmacenamiento: !!con.almacenamiento,
            tipoTasa: k.tipoTasa, valorTasa: +(k.valorTasa * 100).toFixed(7), periodoTasa: k.periodoTasa, capitalizacion: k.capitalizacion ?? 'DIARIA',
            tipoTasaMor: k.tipoTasaMor, valorTasaMor: +(k.valorTasaMor * 100).toFixed(7), periodoTasaMor: k.periodoTasaMor,
            capitalizacionMor: k.capitalizacionMor ?? 'DIARIA', moneda: k.moneda, limiteCredito: k.limiteCredito,
            maxMeses: k.maxMeses, diaCorte: k.diaCorte, diaPago: k.diaPago, crearAcceso: false
          };
          this.listo.set(true);
        });
      } else {
        this.f.moneda = c.monedaDef;
        this.f.diaCorte = c.diaCorteDef;
        this.f.diaPago = c.diaPagoDef;
        this.f.distrito = c.zonas[0]?.nombre ?? '';
        this.listo.set(true);
      }
    });
  }

  guardar(): void {
    this.error.set('');
    this.guardando.set(true);
    const body = {
      ...this.f,
      valorTasa: (this.f.valorTasa ?? 0) / 100,
      valorTasaMor: (this.f.valorTasaMor ?? 0) / 100,
      capitalizacion: this.f.tipoTasa === 'NOMINAL' ? this.f.capitalizacion : null,
      capitalizacionMor: this.f.tipoTasaMor === 'NOMINAL' ? this.f.capitalizacionMor : null
    };
    const peticion = this.id()
      ? this.http.put<ClienteGuardado>(`${API_URL}/negocio/clientes/${this.id()}`, body)
      : this.http.post<ClienteGuardado>(`${API_URL}/negocio/clientes`, body);
    peticion.subscribe({
      next: (g) => {
        if (g.claveTemporal) this.guardado.set(g);
        else this.router.navigate(['/negocio/clientes', g.id]);
      },
      error: (e: Error) => { this.error.set(e.message); this.guardando.set(false); }
    });
  }
}
