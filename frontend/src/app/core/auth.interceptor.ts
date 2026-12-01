import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { AuthService } from './auth.service';

/** Agrega el token a cada petición y traduce los errores a un mensaje en español. */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const token = auth.sesion()?.token;
  const conToken = token ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req;
  return next(conToken).pipe(
    catchError((err: HttpErrorResponse) => {
      if (err.status === 401 && token) {
        auth.logout('expirada');
      }
      return throwError(() => new Error(mensajeDeError(err)));
    })
  );
};

export function mensajeDeError(err: HttpErrorResponse): string {
  if (err.status === 0) {
    return 'No se pudo conectar con el servidor. Si es la primera vez, espera un minuto mientras se enciende.';
  }
  if (err.status === 401) {
    return 'Tu sesión terminó. Vuelve a iniciar sesión.';
  }
  if (err.status === 403) {
    return 'No tienes permiso para esta operación.';
  }
  const mensaje = err.error?.mensaje;
  return typeof mensaje === 'string' && mensaje ? mensaje : 'Ocurrió un error inesperado. Inténtalo de nuevo.';
}
