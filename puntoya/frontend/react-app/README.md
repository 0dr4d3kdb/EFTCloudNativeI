# PuntoYa Frontend (React)

Frontend Vite + React (JavaScript) para la demo EFT PuntoYa. Incluye UI por rol, login JWT local y pantallas para usuarios/tiendas, productos, ventas y estado de pedidos.

## Requisitos

- Node.js 20+
- Backend/gateway disponible en `http://localhost:8080` (o ajustar proxy)

## Ejecución local

```bash
cd puntoya/frontend/react-app
npm install
npm run dev
```

La app queda en `http://localhost:4200`.

### Proxy de desarrollo

`vite.config.js` proxea `/api` hacia `http://localhost:8080`, por lo que el frontend consume rutas como:

- `POST /api/auth/login`
- `GET/POST/PUT/DELETE /api/usuarios`
- `GET/POST /api/tiendas`
- `GET/POST/PUT/DELETE /api/productos`
- `GET/POST /api/ventas`
- `GET /api/estado` (filtro opcional `?ventaId=...`)

## Build

```bash
npm run build
npm run preview
```

## Docker

```bash
docker build -t puntoya-frontend ./puntoya/frontend/react-app
docker run --rm -p 4200:80 puntoya-frontend
```

El contenedor sirve la SPA con Nginx (`try_files` para fallback a `index.html`). En un despliegue completo, el enrutamiento de `/api` debe hacerlo el gateway/ingress.

## Roles y acceso

- **ADMIN**: Dashboard, Usuarios/Tiendas, Productos, Ventas, Estado.
- **TIENDA**: Dashboard, Ventas, Estado.
- **BODEGA**: Dashboard, Productos, Estado (seguimiento/asignación).
- **VENTAS**: Dashboard, Ventas, Estado.

La navegación y las rutas se protegen en el cliente según el rol guardado en sesión.

## Credenciales demo

Dependen de los datos seed del backend. Referencia típica:

- `admin / admin` (ADMIN)
- `tienda / tienda` (TIENDA)
- `bodega / bodega` (BODEGA)
- `ventas / ventas` (VENTAS)

Si el backend usa otras credenciales, usa las configuradas en tu entorno.

## Nota de autenticación

Esta demo **no usa Microsoft Entra ID**. El login es local contra el BFF (`/api/auth/login`), que entrega un JWT. El frontend guarda `token`, `role` y `username` en `localStorage` y envía `Authorization: Bearer <token>` en cada request.
