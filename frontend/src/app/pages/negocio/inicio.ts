import { Component, effect, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { API_URL } from '../../core/config';
import { AuthService } from '../../core/auth.service';
import { FechaTrabajoService } from '../../core/fecha-trabajo.service';
import { Inicio } from '../../core/models';
import { FechaPipe, PctPipe, SolesPipe } from '../../core/formato';

/** Pantalla 08: inicio del administrador del negocio con los indicadores de su cartera. */
@Component({
  selector: 'app-inicio',
  imports: [RouterLink, SolesPipe, FechaPipe, PctPipe],
  template: `
    <header class="titulo">
      <div><h1>Hola, {{ auth.sesion()?.nombre }}</h1><p>{{ auth.sesion()?.nombreTienda }} · hoy {{ datos()?.hoy | fecha }}</p></div>
      <a class="btn" routerLink="/negocio/nueva-venta">+ Nueva venta</a>
    </header>
    @if (error()) { <div class="alerta error">{{ error() }}</div> }
    @if (datos(); as d) {
      <div class="tarjetas">
        <div class="kpi"><span>Total fiado</span><b>{{ d.totalFiado | soles }}</b><small>{{ d.clientesConDeuda }} clientes con deuda · {{ d.usoCartera }}% del límite otorgado</small></div>
        <div class="kpi"><span>Por cobrar</span><b>{{ d.porCobrar | soles }}</b><small>{{ d.estadosPorCobrar }} estados de cuenta pendientes</small></div>
        <div class="kpi alerta-kpi"><span>En mora</span><b>{{ d.enMora | soles }}</b><small>{{ d.clientesEnMora }} cliente(s) · máx. {{ d.maxDiasMora }} días · morosidad {{ d.morosidad }}%</small></div>
        <div class="kpi"><span>Ventas al crédito del mes</span><b>{{ d.ventasMes | soles }}</b><small>{{ d.nVentasMes }} ventas</small></div>
      </div>
      <div class="tarjetas">
        <div class="kpi"><span>Intereses cobrados</span><b>{{ d.interesesCobrados | soles }}</b><small>compensatorios + moratorios</small></div>
        <div class="kpi"><span>Rendimiento pactado promedio</span><b>{{ d.teaPromedio | pct }}</b><small>TEA promedio de tus clientes (TREA de la tienda)</small></div>
      </div>
      <div class="dos-columnas">
        <section class="panel">
          <h3>Próximos pagos (7 días)</h3>
          <table><thead><tr><th>Cliente</th><th>Fecha de pago</th><th>Total</th><th>Estado</th></tr></thead><tbody>
            @for (p of d.proximos; track p.idEstadoCuenta) {
              <tr><td>{{ p.cliente }}</td><td>{{ p.fechaPago | fecha }}</td><td>{{ p.total | soles }}</td><td><span class="chip aviso">Vence en {{ p.diasParaVencer }} días</span></td></tr>
            } @empty { <tr><td colspan="4" class="vacio">No hay pagos en los próximos 7 días.</td></tr> }
          </tbody></table>
          <a routerLink="/negocio/estados-cuenta">Ver todos los estados de cuenta →</a>
        </section>
        <section class="panel">
          <h3>Clientes en mora</h3>
          <table><thead><tr><th>Cliente</th><th>Venció</th><th>Total hoy</th></tr></thead><tbody>
            @for (p of d.enMoraLista; track p.idEstadoCuenta) {
              <tr><td>{{ p.cliente }}</td><td>{{ p.fechaPago | fecha }} · {{ p.diasMora }} d</td><td>{{ p.totalHoy | soles }}</td></tr>
            } @empty { <tr><td colspan="3" class="vacio">Ningún cliente en mora.</td></tr> }
          </tbody></table>
          <div class="botones"><a class="btn sec" routerLink="/negocio/clientes/nuevo">Registrar cliente</a><a class="btn sec" routerLink="/negocio/pagos">Registrar pago</a></div>
        </section>
      </div>
    }
  `
})
export class InicioPage {
  private http = inject(HttpClient);
  readonly auth = inject(AuthService);
  private fecha = inject(FechaTrabajoService);
  readonly datos = signal<Inicio | null>(null);
  readonly error = signal('');

  constructor() {
    effect(() => {
      this.fecha.fecha();
      this.http.get<Inicio>(`${API_URL}/negocio/inicio`, { params: this.fecha.params() })
        .subscribe({ next: (d) => this.datos.set(d), error: (e: Error) => this.error.set(e.message) });
    });
  }
}
