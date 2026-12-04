import { Routes } from '@angular/router';
import { invitadoGuard, perfilGuard, sesionGuard } from './core/guards';
import { Layout } from './shared/layout';

/** Rutas de la app, separadas por perfil. */
export const routes: Routes = [
  { path: 'login', canActivate: [invitadoGuard], loadComponent: () => import('./pages/auth/login').then((m) => m.Login) },
  { path: 'verificar', loadComponent: () => import('./pages/auth/verificar').then((m) => m.Verificar) },
  {
    path: '',
    component: Layout,
    children: [
      {
        path: 'plataforma',
        canActivate: [perfilGuard('ADMIN_PLATAFORMA')],
        children: [
          { path: 'tiendas', loadComponent: () => import('./pages/plataforma/tiendas').then((m) => m.Tiendas) },
          { path: 'tiendas/nueva', loadComponent: () => import('./pages/plataforma/tienda-form').then((m) => m.TiendaForm) },
          { path: 'tiendas/:id', loadComponent: () => import('./pages/plataforma/tienda-form').then((m) => m.TiendaForm) },
          { path: 'rubros', loadComponent: () => import('./pages/plataforma/rubros').then((m) => m.Rubros) },
          { path: 'tasa-maxima', loadComponent: () => import('./pages/plataforma/tasa-maxima').then((m) => m.TasaMaxima) },
          { path: 'auditoria', loadComponent: () => import('./pages/plataforma/auditoria').then((m) => m.AuditoriaPage) },
          { path: '', pathMatch: 'full', redirectTo: 'tiendas' }
        ]
      },
      {
        path: 'negocio',
        canActivate: [perfilGuard('ADMIN_NEGOCIO')],
        children: [
          { path: 'inicio', loadComponent: () => import('./pages/negocio/inicio').then((m) => m.InicioPage) },
          { path: 'configuracion', loadComponent: () => import('./pages/negocio/configuracion').then((m) => m.Configuracion) },
          { path: 'catalogo', loadComponent: () => import('./pages/negocio/catalogo').then((m) => m.Catalogo) },
          { path: 'catalogo/nuevo', loadComponent: () => import('./pages/negocio/item-form').then((m) => m.ItemForm) },
          { path: 'catalogo/:id', loadComponent: () => import('./pages/negocio/item-form').then((m) => m.ItemForm) },
          { path: 'clientes', loadComponent: () => import('./pages/negocio/clientes').then((m) => m.Clientes) },
          { path: 'clientes/nuevo', loadComponent: () => import('./pages/negocio/cliente-form').then((m) => m.ClienteForm) },
          { path: 'clientes/:id/editar', loadComponent: () => import('./pages/negocio/cliente-form').then((m) => m.ClienteForm) },
          { path: 'clientes/:id', loadComponent: () => import('./pages/negocio/cliente-detalle').then((m) => m.ClienteDetallePage) },
          { path: 'nueva-venta', loadComponent: () => import('./pages/negocio/nueva-venta').then((m) => m.NuevaVenta) },
          { path: 'ventas', loadComponent: () => import('./pages/negocio/ventas').then((m) => m.Ventas) },
          { path: 'ventas/:id', loadComponent: () => import('./pages/negocio/venta-detalle').then((m) => m.VentaDetalle) },
          { path: 'estados-cuenta', loadComponent: () => import('./pages/negocio/estados-cuenta').then((m) => m.EstadosCuenta) },
          { path: 'estados-cuenta/:id', loadComponent: () => import('./pages/negocio/estado-detalle').then((m) => m.EstadoDetallePage) },
          { path: 'pagos', loadComponent: () => import('./pages/negocio/pagos').then((m) => m.Pagos) },
          { path: 'pagos/registrar/:id', loadComponent: () => import('./pages/negocio/registrar-pago').then((m) => m.RegistrarPago) },
          { path: '', pathMatch: 'full', redirectTo: 'inicio' }
        ]
      },
      {
        path: 'cliente',
        canActivate: [perfilGuard('CLIENTE')],
        children: [
          { path: 'mi-deuda', loadComponent: () => import('./pages/cliente/mi-deuda').then((m) => m.MiDeudaPage) },
          { path: 'mi-cronograma', loadComponent: () => import('./pages/cliente/mi-cronograma').then((m) => m.MiCronograma) },
          { path: 'historial', loadComponent: () => import('./pages/cliente/historial').then((m) => m.Historial) },
          { path: 'mis-datos', loadComponent: () => import('./pages/cliente/mis-datos').then((m) => m.MisDatos) },
          { path: '', pathMatch: 'full', redirectTo: 'mi-deuda' }
        ]
      },
      { path: 'cuenta/clave', canActivate: [sesionGuard], loadComponent: () => import('./pages/comun/cambiar-clave').then((m) => m.CambiarClave) }
    ]
  },
  { path: '**', redirectTo: 'login' }
];
