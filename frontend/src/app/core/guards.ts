import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';
import { Perfil } from './models';

/** Deja pasar solo si hay sesión y el perfil es el de la ruta. */
export function perfilGuard(perfil: Perfil): CanActivateFn {
  return () => {
    const auth = inject(AuthService);
    const router = inject(Router);
    if (!auth.sesion()) {
      return router.parseUrl('/login');
    }
    return auth.perfil() === perfil ? true : router.parseUrl(auth.inicio());
  };
}

/** Si ya hay sesión, el login lleva directo al inicio del perfil. */
export const invitadoGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.sesion() ? inject(Router).parseUrl(auth.inicio()) : true;
};

/** Cualquier usuario con sesión. */
export const sesionGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.sesion() ? true : inject(Router).parseUrl('/login');
};
