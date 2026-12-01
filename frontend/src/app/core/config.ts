/**
 * Dirección de la API: en local usa el backend de la laptop; desplegado usa Render.
 * Cambia API_PRODUCCION por la URL real de Render.
 */
const API_PRODUCCION = 'https://fiadito-api.onrender.com/api';

export const API_URL = ['localhost', '127.0.0.1'].includes(location.hostname)
  ? 'http://localhost:8080/api'
  : API_PRODUCCION;
