# ST-05 — Configurar implementación de prueba del frontend

> Issue: #87 · Sprint 8 · Área: DevOps · Prioridad: Media · Estimación: 3 pts

## 1. Arquitectura de despliegue

- **Frontend:** Angular 21 desplegado en **Netlify** (alternativa aprobada a Firebase Hosting).
- **Backend:** Spring Boot 3.2.5 (Java 17) desplegado en **Render**.
- **Base de datos:** MySQL en **Aiven** (conexión TLS).
- **API:** el navegador consume `/api/*` en el **mismo origen** de Netlify; Netlify hace proxy hacia Render. Así se evita configurar CORS en Spring Security.
- **WebSocket (STOMP):** conexión directa `wss://<backend-render>/ws`, configurada en `frontend/src/index.html` mediante `window.RESQ_WS_URL`.
- **Mapa:** Leaflet + OpenStreetMap (sin API Key). La geolocalización exige contexto seguro (`window.isSecureContext`), que Netlify provee por HTTPS.

## 2. Configuración de Netlify (frontend)

Archivo `netlify.toml` en la raíz del repo:

```toml
[build]
  base = "frontend"
  command = "npm ci && npm run build"
  publish = "dist/angular-frontend/browser"

# Proxy /api/* -> backend Render (mismo origen para el navegador, sin CORS)
[[redirects]]
  from = "/api/*"
  to = "https://resq-backend-ui24.onrender.com/api/:splat"
  status = 200
  force = false

# Fallback SPA: rutas de Angular (/login, /casos, /perfil, ...) sirven index.html
[[redirects]]
  from = "/*"
  to = "/index.html"
  status = 200