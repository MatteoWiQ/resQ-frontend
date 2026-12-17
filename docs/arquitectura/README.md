# Documentación de arquitectura y optimizaciones — ResQ

> Issue: **ST-06 / #88** · Sprint 8 · Área: Arquitectura / QA · Estimación: 2 pts

## Índice

1. [Diagrama de arquitectura](01-diagrama-arquitectura.md) — *Se actualiza el diagrama de arquitectura.*
2. [Flujos y almacenamiento de archivos](02-flujos-y-almacenamiento.md) — *Flujos Angular → Spring Boot → MySQL y almacenamiento de archivos.*
3. [Decisiones de arquitectura](03-decisiones-arquitectura.md) — *Decisiones sobre caché, paginación y despliegue.*
4. [Resultados de pruebas](04-resultados-pruebas.md) — *Resultados de las pruebas adjuntos.*

## Componentes del sistema

| Componente | Ubicación | Tecnología | Despliegue |
|---|---|---|---|
| Frontend | `frontend/` | Angular 21, Leaflet, OpenStreetMap, `@stomp/stompjs` | Netlify (HTTPS) |
| Backend | `backend/` | Spring Boot 3.2.5, Java 17, Spring Security JWT, WebSocket STOMP | Render |
| Base de datos | Aiven MySQL (`resq_db`, puerto 23250, TLS) | MySQL + Spring Data JPA / Hibernate | Aiven |
| Proxy / borde | `netlify.toml` | Redirects `/api/*` → Render, `/*` → `/index.html` | Netlify CDN |
| Almacenamiento de archivos | `uploads/reportes` y `uploads/mensajes` | `FotoStorageService`, `AdjuntoMensajeStorageService` | Filesystem local en Render (efímero en plan free) |

## Documentos relacionados

- [Guía de despliegue de prueba del frontend (ST-05)](../deploy-prueba-frontend.md)
- [Contrato WebSocket](../../backend/docs/websocket-contract.md)
- [Paginación de reportes](../../backend/docs/paginacion-reportes.md)