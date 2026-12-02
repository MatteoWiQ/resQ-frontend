# ResQ

Monorepo de ResQ: frontend Angular y backend Spring Boot.

## Estructura

- `frontend/`: Angular 21. Build con `npm run build`; la salida queda en
  `frontend/dist/angular-frontend/browser`.
- `backend/`: Spring Boot 3.2.5 sobre Java 17. Build con `./mvnw clean package`.
- `netlify.toml`: deploy del frontend en Netlify (base `frontend`, proxy `/api/*`).
- `render.yaml`: blueprint del backend en Render (Docker, `rootDir: backend`).

## Desarrollo local

### Frontend

```powershell
cd frontend
npm ci
npm start
```

Abre `http://localhost:4200`. El proxy de `frontend/proxy.conf.json` manda
`/api` y `/ws` a `http://localhost:8080`. En despliegue, el WebSocket se
configura con `window.RESQ_WS_URL` en `frontend/src/index.html`.

### Backend

Requiere Java 17 o 21 y `DB_PASSWORD` en el entorno.

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

La API queda en `http://localhost:8080`. Ver `backend/README.md` para el resto
de variables, migraciones y tests.

## Despliegue

- **Frontend (Netlify):** el sitio existente sigue apuntando a este repo. Netlify
  lee `netlify.toml`, construye desde `frontend/` y publica
  `dist/angular-frontend/browser`. El proxy `/api/*` apunta al backend actual.
- **Backend (Render):** crear un Blueprint desde este repo; `render.yaml` define
  el servicio Docker. Configurar a mano `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` y
  `JWT_SECRET` (misma base Aiven y mismo `JWT_SECRET` que el backend actual para
  no invalidar las sesiones existentes).
- **WebSocket:** al cambiar la URL del backend en Render, actualizar
  `window.RESQ_WS_URL` en `frontend/src/index.html` y el destino del proxy
  `/api/*` en `netlify.toml`.

## Fotos (HU-10)

Render free no persiste `uploads/` entre reinicios. El repo conserva la foto de
ejemplo referenciada por la base; las fotos subidas en producción se pierden al
reciclar el servicio. Ver la nota en `render.yaml`.
