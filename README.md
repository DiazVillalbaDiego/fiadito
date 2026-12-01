# Fiadito

Aplicación web de cuenta corriente para los fiados de negocios de barrio (trabajo final SI642 – Finanzas e Ingeniería Económica, UPC 2026-20).

- **Frontend:** Angular 22 (TypeScript), en `frontend/`
- **Backend:** Spring Boot 4.1 (Java 21), en `backend/`
- **Base de datos:** PostgreSQL 18
- **Despliegue:** Vercel (frontend), Render (backend con Docker) y Aiven (base de datos)

## 1. Requisitos en tu laptop

| Herramienta | Versión | Para qué |
|---|---|---|
| JDK | 21 (Temurin o el de IntelliJ) | Backend |
| Maven | 3.9+ (o el wrapper de IntelliJ) | Compilar el backend |
| Node.js | 22 LTS o 24 LTS | Frontend |
| Docker Desktop | cualquiera reciente | PostgreSQL local |

## 2. Base de datos local

```powershell
docker compose up -d
```

Levanta PostgreSQL 18 en `localhost:5432`, con base `fiadito`, usuario `fiadito` y clave `fiadito_local`. Esa clave es solo para tu laptop.

## 3. Backend

1. Abre la carpeta `backend` en IntelliJ.
2. En *Run > Edit Configurations > Environment variables*, pon las variables de `backend/.env.example`. Como mínimo: `JWT_SECRET`, `SEED_CLAVE` y `MFA_MOSTRAR_CODIGO=true`.
3. Ejecuta `FiaditoApplication`, o en PowerShell:

```powershell
cd backend
$env:JWT_SECRET="una-frase-larga-de-al-menos-32-caracteres"; $env:SEED_CLAVE="UnaClaveSegura#2026"; $env:MFA_MOSTRAR_CODIGO="true"
mvn spring-boot:run
```

4. Corre las pruebas de las fórmulas (juegos de prueba 1 y 2 del informe):

```powershell
mvn test
```

La primera vez, si la base está vacía, se cargan los **datos de demostración**:

| Perfil | Correo | Contraseña |
|---|---|---|
| Administrador de la plataforma | admin@fiadito.pe | la de `SEED_CLAVE` |
| Administrador del negocio (Bodega Don Lucho) | diego@bodegadonlucho.pe | la de `SEED_CLAVE` |
| Cliente (Carmen Torres) | carmen.torres@gmail.com | clave temporal que sale en el log del backend al cargar la demo (`[Correo apagado] ...`); se cambia al primer ingreso |

Con `MFA_MOSTRAR_CODIGO=true`, el código de verificación se muestra en pantalla (modo demostración). En producción se usa `MAIL_HABILITADO=true` con un correo real.

## 4. Frontend

La carpeta `frontend/` ya trae todo el proyecto de Angular (package.json, angular.json, tsconfig). Solo hay que instalar y ejecutar:

```powershell
cd frontend
npm install
npx ng serve
```

Abre http://localhost:4200.

## 5. Demostración con los juegos de prueba

1. Entra como `diego@bodegadonlucho.pe` y en el menú pon **Fecha de trabajo = 22/09/2026**.
2. **Juego 1:** en *Clientes > Carmen Torres > Compras* está la cocina de S/ 600 en 3 cuotas. El cronograma muestra S/ 606.85, cuota S/ 215.14 y TCEA 45.00%.
3. **Juego 2:** en *Estados de cuenta > Generar corte del 20/09/2026*. El estado de Rosa Quispe sale S/ 207.15 (0.88 + 1.61 + 0.26 de interés). La compra del 22/09 pasa a octubre.
4. En *Pagos > Rosa > Registrar pago* con fecha 02/10/2026: 6 días de mora, 1.04 + 0.48, total **S/ 208.67**, TCEA 40.16%.
5. Luis Huamán aparece en mora (corte 10/09, pago 15/09).

## 6. Despliegue

Los pasos completos están en `02_Aplicacion_y_stack.md`. En resumen:

1. Crear PostgreSQL gratis en Aiven y copiar host, puerto, base, usuario y clave.
2. En Render: *New Web Service*, repo de GitHub, *Root Directory* `backend`, *Runtime* Docker, y las variables de entorno.
3. En Vercel: *Root Directory* `frontend`, *Framework* Angular. Antes, cambiar `API_PRODUCCION` en `src/app/core/config.ts` por la URL de Render.
4. En Render, `CORS_ORIGENES` debe tener la URL de Vercel.
