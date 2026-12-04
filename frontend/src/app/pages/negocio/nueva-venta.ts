import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { API_URL } from '../../core/config';
import { FechaTrabajoService } from '../../core/fecha-trabajo.service';
import { ClienteResumen, Item, VentaVista } from '../../core/models';
import { DniOcultoPipe, FechaPipe, MontoPipe, PERIODOS, PctPipe, SolesPipe, teaDe } from '../../core/formato';
import { Ayuda } from '../../shared/ayuda';

interface Linea { item: Item; cantidad: number; }

/** Pantallas 15 y 16: nueva venta al crédito en dos pasos (cliente e ítems, luego modalidad con vista previa). */
@Component({
  selector: 'app-nueva-venta',
  imports: [FormsModule, RouterLink, DniOcultoPipe, FechaPipe, MontoPipe, PctPipe, SolesPipe, Ayuda],
  template: `
    <header class="titulo">
      <div><h1>Nueva venta · paso {{ paso() }} de 2: {{ paso() === 1 ? 'cliente e ítems' : 'modalidad' }}</h1>
        <p>Fecha y hora de la compra:
          <input type="datetime-local" [(ngModel)]="fechaHora" (ngModelChange)="paso() === 2 && simular()" />
          <app-ayuda texto="Por defecto es ahora. Puedes poner la fecha real si registras la compra más tarde." /></p></div>
    </header>
    @if (registrada(); as v) {
      <section class="panel">
        <div class="alerta ok">Venta #{{ v.id }} registrada para {{ v.cliente }} por {{ v.monto | soles: v.moneda }} con {{ v.tasaTexto }} ({{ v.teaTexto }}).</div>
        <div class="botones"><a class="btn" [routerLink]="['/negocio/ventas', v.id]">Ver venta</a><button class="btn sec" (click)="reiniciar()">Registrar otra venta</button></div>
      </section>
    } @else {
      <div class="dos-columnas ancho">
        <section class="panel">
          @if (paso() === 1) {
            <h3>1. Cliente</h3>
            <select [(ngModel)]="idCliente" (ngModelChange)="tocar()">
              <option [ngValue]="null">Elige un cliente…</option>
              @for (c of clientes(); track c.id) { <option [ngValue]="c.id">{{ c.nombres }} · DNI {{ c.dni | dniOculto }}</option> }
            </select>
            <h3>2. Ítems</h3>
            <input class="buscar" placeholder="⌕ Buscar en el catálogo" [(ngModel)]="busqueda" />
            <div class="lista-items">
              @for (i of encontrados(); track i.id) {
                <button class="item-opcion" (click)="agregar(i)">
                  <b>{{ i.nombre }}</b><small>{{ i.marca }} · {{ i.unidad }} · crédito {{ i.precioCredito | soles }}</small>
                  <span class="chip" [class.ok]="i.permiteCuotas">{{ i.permiteCuotas ? 'Fin de mes o cuotas' : 'Solo fin de mes' }}</span>
                </button>
              }
            </div>
          } @else if (vista(); as v) {
            <h3>3. Modalidad de pago</h3>
            <div class="fila">
              <label class="check"><input type="radio" name="mod" value="FIN_MES" [(ngModel)]="modalidad" (ngModelChange)="simular()" /> Fin de mes</label>
              <label class="check"><input type="radio" name="mod" value="CUOTAS" [(ngModel)]="modalidad" (ngModelChange)="simular()" [disabled]="!v.todosPermitenCuotas" /> En cuotas</label>
              @if (modalidad === 'CUOTAS') {
                <label>N.° de cuotas <app-ayuda texto="Máximo pactado con el cliente." />
                  <select [(ngModel)]="nCuotas" (ngModelChange)="simular()">@for (n of meses(); track n) { <option [ngValue]="n">{{ n }}</option> }</select>
                </label>
              }
            </div>
            @if (!v.todosPermitenCuotas) { <p class="nota">Hay ítems que solo se pueden pagar a fin de mes.</p> }
            <div class="tasa-venta">
              <h3>Tasa de esta compra
                <app-ayuda texto="Viene con la tasa pactada con el cliente. Puedes cambiarla solo para esta compra; no puede pasar la tasa máxima del BCRP." />
                @if (v.tasaEspecial) { <span class="chip especial">Distinta a la pactada</span> } @else { <span class="chip ok">Tasa pactada</span> }
              </h3>
              <div class="fila">
                <label>Tipo <select [(ngModel)]="tasa.tipoTasa" (ngModelChange)="cambiarTasa()"><option value="EFECTIVA">Efectiva</option><option value="NOMINAL">Nominal</option></select></label>
                <label>Valor (%) <input type="number" step="0.0000001" min="0" [(ngModel)]="tasa.valor" (change)="cambiarTasa()" /></label>
                <label>Periodo <select [(ngModel)]="tasa.periodoTasa" (ngModelChange)="cambiarTasa()">@for (p of periodos; track p.valor) { <option [value]="p.valor">{{ p.texto }}</option> }</select></label>
                @if (tasa.tipoTasa === 'NOMINAL') {
                  <label>Capitalización <select [(ngModel)]="tasa.capitalizacion" (ngModelChange)="cambiarTasa()">@for (p of periodos; track p.valor) { <option [value]="p.valor">{{ p.texto }}</option> }</select></label>
                }
              </div>
              @if (teaTasa(); as t) {
                <div class="alerta" [class.ok]="dentroTope(t, v)" [class.error]="!dentroTope(t, v)">
                  {{ dentroTope(t, v) ? '✓' : '✗' }} Equivale a una TEA de {{ t | pct }}; la tasa máxima del BCRP es {{ v.condiciones.topeTea | pct }}.
                </div>
              }
              <p class="nota">Pactada con el cliente: {{ v.condiciones.tasaPactadaTexto }} ({{ v.condiciones.teaPactadaTexto }}).
                @if (v.tasaEspecial) { <button class="link" (click)="usarPactada()">Usar la tasa pactada</button> }</p>
            </div>
            @if (v.modalidad === 'FIN_MES') {
              <div class="alerta info">
                {{ v.despuesDelCorte ? 'La compra es después del corte, así que pasa al ciclo siguiente.' : 'La compra es antes del corte (' + (v.fechaCorte | fecha) + ' ' + v.horaCorte.substring(0, 5) + ').' }}
                Se paga el {{ v.fechaPago | fecha }}: {{ v.diasHastaPago }} días de interés con {{ v.tasaTexto }} ({{ v.teaTexto }}).
              </div>
              <div class="tarjetas">
                <div class="kpi"><span>Monto</span><b>{{ v.monto | soles: v.moneda }}</b></div>
                <div class="kpi"><span>Tasa aplicada</span><b>{{ v.tasaTexto }}</b><small>{{ v.teaTexto }} · TED {{ v.ted | pct: 4 }}</small></div>
                <div class="kpi"><span>Interés estimado al {{ v.fechaPago | fecha }}</span><b>{{ v.interesEstimado | soles: v.moneda }}</b><small>{{ v.diasHastaPago }} días</small></div>
                <div class="kpi"><span>Total estimado</span><b>{{ v.totalEstimado | soles: v.moneda }}</b><small>con {{ v.tasaTexto }} ({{ v.teaTexto }})</small></div>
              </div>
            } @else {
              <h3>Vista previa del cronograma (método francés)</h3>
              <div class="alerta info">
                La compra es {{ v.despuesDelCorte ? 'después' : 'antes' }} del corte ({{ v.fechaCorte | fecha }} {{ v.horaCorte.substring(0, 5) }}):
                hay {{ v.diasGracia }} días de gracia total hasta el {{ v.fechaPago | fecha }}, así que la deuda se capitaliza a
                {{ v.capitalGracia | soles: v.moneda }} antes de calcular la cuota.
              </div>
              <div class="tarjetas">
                <div class="kpi"><span>Tasa aplicada</span><b>{{ v.tasaTexto }}</b><small>{{ v.teaTexto }}</small></div>
                <div class="kpi"><span>TEM</span><b>{{ v.tem | pct: 4 }}</b></div>
                <div class="kpi"><span>Cuota</span><b>{{ v.cuota | soles: v.moneda }}</b></div>
                <div class="kpi"><span>TCEA</span><b>{{ v.tcea | pct }}</b></div>
              </div>
              <table>
                <thead><tr><th>N°</th><th>Fecha</th><th>Saldo inicial</th><th>Interés</th><th>Amort.</th><th>Cuota</th><th>Saldo final</th></tr></thead>
                <tbody>
                  @for (f of v.cronograma; track f.numero) {
                    <tr><td>{{ f.numero }}</td><td>{{ f.fecha | fecha }}</td><td>{{ f.saldoInicial | monto }}</td><td>{{ f.interes | monto }}</td>
                      <td>{{ f.amortizacion | monto }}</td><td>{{ f.cuota | monto }}</td><td>{{ f.saldoFinal | monto }}</td></tr>
                  }
                </tbody>
              </table>
            }
          }
        </section>
        <section class="panel">
          @if (cliente(); as c) {
            <h3>Cliente</h3>
            <p><b>{{ c.nombres }}</b></p>
            <div class="fila"><span>Límite <b>{{ c.limite | soles: c.moneda }}</b></span><span>Disponible <b>{{ c.limite - c.deuda | soles: c.moneda }}</b></span></div>
          }
          <h3>Ítems de la venta</h3>
          <table>
            <thead><tr><th>Ítem</th><th>Cant.</th><th>Precio crédito</th><th>Subtotal</th><th></th></tr></thead>
            <tbody>
              @for (l of lineas(); track l.item.id; let i = $index) {
                <tr><td>{{ l.item.nombre }}</td>
                  <td>@if (paso() === 1) { <input class="cant" type="number" min="0.001" step="any" [ngModel]="l.cantidad" (ngModelChange)="cantidad(i, $event)" /> } @else { {{ l.cantidad }} }</td>
                  <td>{{ l.item.precioCredito | monto }}</td><td>{{ l.item.precioCredito * l.cantidad | monto }}</td>
                  <td>@if (paso() === 1) { <button class="link peligro" (click)="quitar(i)">×</button> }</td></tr>
              } @empty { <tr><td colspan="5" class="vacio">Agrega ítems del catálogo.</td></tr> }
            </tbody>
            <tfoot><tr><td colspan="3"><b>Total</b></td><td><b>{{ total() | soles }}</b></td><td></td></tr></tfoot>
          </table>
          @if (cliente(); as c) {
            @if (total() > c.limite - c.deuda) { <div class="alerta error">✗ El total supera el crédito disponible.</div> }
            @else if (total() > 0) { <div class="alerta ok">✓ El total no supera el crédito disponible.</div> }
          }
          @if (error()) { <div class="alerta error">{{ error() }}</div> }
          <div class="botones">
            @if (paso() === 1) {
              <a class="btn sec" routerLink="/negocio/inicio">Cancelar</a>
              <button class="btn" [disabled]="!idCliente || !lineas().length" (click)="continuar()">Continuar ›</button>
            } @else {
              <button class="btn sec" (click)="paso.set(1)">‹ Volver</button>
              <button class="btn" [disabled]="guardando() || !vista()" (click)="registrar()">Registrar venta</button>
            }
          </div>
        </section>
      </div>
    }
  `
})
export class NuevaVenta implements OnInit {
  private http = inject(HttpClient);
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private fecha = inject(FechaTrabajoService);

  readonly clientes = signal<ClienteResumen[]>([]);
  readonly items = signal<Item[]>([]);
  readonly lineas = signal<Linea[]>([]);
  readonly paso = signal(1);
  readonly vista = signal<VentaVista | null>(null);
  readonly registrada = signal<VentaVista | null>(null);
  readonly error = signal('');
  readonly guardando = signal(false);
  readonly version = signal(0);
  idCliente: number | null = null;
  busqueda = '';
  modalidad = 'FIN_MES';
  nCuotas = 3;
  fechaHora = '';
  readonly periodos = PERIODOS;
  tasa = { tipoTasa: 'EFECTIVA', valor: null as number | null, periodoTasa: 'ANUAL', capitalizacion: 'DIARIA' };
  tasaPropia = false;

  readonly total = computed(() => Math.round(this.lineas().reduce((s, l) => s + l.item.precioCredito * l.cantidad, 0) * 100) / 100);

  ngOnInit(): void {
    this.fechaHora = this.ahora();
    const pre = this.route.snapshot.queryParamMap.get('cliente');
    if (pre) this.idCliente = Number(pre);
    this.http.get<ClienteResumen[]>(`${API_URL}/negocio/clientes`).subscribe((c) => this.clientes.set(c.filter((x) => x.estado === 'ACTIVO')));
    this.http.get<Item[]>(`${API_URL}/negocio/items`).subscribe((i) => this.items.set(i));
  }

  private ahora(): string {
    const d = new Date();
    const hhmm = `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
    return `${this.fecha.hoy()}T${hhmm}`;
  }

  tocar(): void {
    this.version.update((v) => v + 1);
  }

  cliente(): ClienteResumen | null {
    this.version();
    return this.clientes().find((c) => c.id === this.idCliente) ?? null;
  }

  meses(): number[] {
    return Array.from({ length: this.vista()?.maxMeses ?? 1 }, (_, i) => i + 1);
  }

  encontrados(): Item[] {
    const t = this.busqueda.trim().toLowerCase();
    return this.items().filter((i) => !t || i.nombre.toLowerCase().includes(t) || (i.marca ?? '').toLowerCase().includes(t)).slice(0, 12);
  }

  agregar(i: Item): void {
    this.lineas.update((ls) => {
      const existe = ls.find((l) => l.item.id === i.id);
      return existe ? ls.map((l) => (l === existe ? { ...l, cantidad: l.cantidad + 1 } : l)) : [...ls, { item: i, cantidad: 1 }];
    });
  }

  cantidad(i: number, valor: number): void {
    this.lineas.update((ls) => ls.map((l, k) => (k === i ? { ...l, cantidad: Number(valor) || 0 } : l)));
  }

  quitar(i: number): void {
    this.lineas.update((ls) => ls.filter((_, k) => k !== i));
  }

  private cuerpo() {
    const propia = this.tasaPropia && this.tasa.valor;
    return {
      idCliente: this.idCliente,
      items: this.lineas().map((l) => ({ idItem: l.item.id, cantidad: l.cantidad })),
      modalidad: this.modalidad,
      nCuotas: this.modalidad === 'CUOTAS' ? this.nCuotas : null,
      fechaHora: this.fechaHora.length === 16 ? `${this.fechaHora}:00` : this.fechaHora,
      tipoTasa: propia ? this.tasa.tipoTasa : null,
      valorTasa: propia ? (this.tasa.valor ?? 0) / 100 : null,
      periodoTasa: propia ? this.tasa.periodoTasa : null,
      capitalizacion: propia && this.tasa.tipoTasa === 'NOMINAL' ? this.tasa.capitalizacion : null
    };
  }

  continuar(): void {
    this.modalidad = 'FIN_MES';
    this.tasaPropia = false;
    this.simular(() => this.paso.set(2));
  }

  /** La tasa se cambió a mano: se usa solo en esta compra. */
  cambiarTasa(): void {
    this.tasaPropia = true;
    this.simular();
  }

  usarPactada(): void {
    this.tasaPropia = false;
    this.simular();
  }

  teaTasa(): number | null {
    return teaDe(this.tasa.tipoTasa, this.tasa.valor, this.tasa.periodoTasa, this.tasa.capitalizacion);
  }

  dentroTope(tea: number, v: VentaVista): boolean {
    return v.condiciones.topeTea === null || tea <= v.condiciones.topeTea + 1e-9;
  }

  simular(despues?: () => void): void {
    this.error.set('');
    this.http.post<VentaVista>(`${API_URL}/negocio/ventas/simular`, this.cuerpo()).subscribe({
      next: (v) => {
        this.vista.set(v);
        if (!this.tasaPropia && v.tasa) {
          this.tasa = { tipoTasa: v.tasa.tipoTasa, valor: +(v.tasa.valorTasa * 100).toFixed(7), periodoTasa: v.tasa.periodoTasa,
            capitalizacion: v.tasa.capitalizacion ?? 'DIARIA' };
        }
        if (this.modalidad === 'CUOTAS' && this.nCuotas > v.maxMeses) this.nCuotas = v.maxMeses;
        despues?.();
      },
      error: (e: Error) => this.error.set(e.message)
    });
  }

  registrar(): void {
    this.error.set('');
    this.guardando.set(true);
    this.http.post<VentaVista>(`${API_URL}/negocio/ventas`, this.cuerpo()).subscribe({
      next: (v) => { this.registrada.set(v); this.guardando.set(false); },
      error: (e: Error) => { this.error.set(e.message); this.guardando.set(false); }
    });
  }

  reiniciar(): void {
    this.registrada.set(null);
    this.vista.set(null);
    this.lineas.set([]);
    this.paso.set(1);
    this.tasaPropia = false;
    this.fechaHora = this.ahora();
    this.router.navigate(['/negocio/nueva-venta']);
  }
}
