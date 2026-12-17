# 1. Diagrama de arquitectura actualizado

> Criterio de aceptación: **Se actualiza el diagrama de arquitectura.**

## 1.1 Diagrama de contenedores y despliegue

```mermaid
flowchart TB
  subgraph Cliente["Navegador del usuario (HTTPS)"]
    SPA["Angular 21 SPA<br/>Router SPA, Signals, HttpClient,<br/>authInterceptor JWT, STOMP"]
    MAPA["Leaflet + OpenStreetMap<br/>Selector de ubicación"]
    GEO["Geolocation API<br/>(Secure Context HTTPS)"]
    LS["localStorage<br/>resq_token / resq_usuario_actual"]
    SPA --- MAPA
    SPA --- GEO
    SPA --- LS
  end

  subgraph Borde["Netlify CDN (HTTPS)"]
    NET["Netlify Hosting + Redirects<br/>/* -> /index.html (SPA fallback)<br/>/api/* -> Render /api/:splat (proxy)"]
  end

  subgraph Backend["Render — resq-backend (Docker / Java 17)"]
    SEC["Spring Security Stateless<br/>JwtAuthenticationFilter<br/>RestAuthenticationEntryPoint"]
    REST["Controllers REST /api/**<br/>Reportes, Usuarios, Auth, Chat,<br/>Organizaciones, Voluntariado, Métricas"]
    SVC["Services / Lógica de negocio<br/>FotoStorageService, AdjuntoMensajeStorageService,<br/>MetricasService, EventoWebSocketService"]
    WS["WebSocket STOMP /ws<br/>JwtChannelInterceptor<br/>Broker simple /topic /queue /app<br/>EventoReplayStore (máx. 50)"]
    FS["Filesystem local efímero<br/>FOTOS_DIR=uploads/reportes<br/>MENSAJES_DIR=uploads/mensajes"]
    SEC --> REST
    REST --> SVC
    WS --> SVC
    SVC --> FS
  end

  subgraph Datos["Persistencia y servicios externos"]
    MYSQL[("MySQL — Aiven resq_db<br/>TLS useSSL=true:23250")]
    OSM["Tiles OpenStreetMap<br/>tile.openstreetmap.org"]
    SMTP["SMTP opcional<br/>(sin host: solo log)"]
  end

  SPA -- "HTTPS /api/* (mismo origen)" --> NET
  NET -- "Proxy HTTPS" --> SEC
  SPA -- "WSS wss://resq-backend-ui24.onrender.com/ws" --> WS
  MAPA -- "HTTPS tiles" --> OSM
  SVC -- "JPA / Hibernate<br/>ddl-auto=update" --> MYSQL
  SVC -. "Correo" .-> SMTP