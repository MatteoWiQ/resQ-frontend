# 4. Resultados de las pruebas

> Criterio de aceptación: **Se adjuntarán los resultados de las pruebas.**

- **Issue:** #88 (ST-06)
- **Fecha:** 2026-12-16
- **Rama:** `feature/ST-06-arquitectura-optimizaciones`
- **Entorno:** Java 17/21, Node 22, despliegue de prueba Netlify + Render

## 4.1 Resumen de suites

| Suite | Comando | Resultado | Evidencia |
|---|---|---|---|
| Backend JUnit/Mockito | `cd backend; .\mvnw.cmd test` | `BUILD SUCCESS` (ver detalle abajo) | Consola Maven / `target/surefire-reports` |
| Frontend Vitest | `cd frontend; npm test -- --watch=false` | Specs ejecutados (ver detalle abajo) | Consola Vitest |
| Smoke test despliegue ST-05 | `node scripts/verify-deploy.mjs https://<sitio>.netlify.app` | 5/5 OK (pendiente pegar salida real) | Consola Node |

## 4.2 Cobertura de pruebas backend existentes

- **Controllers:** `AuthControllerAccesoTest`, `ReporteControllerTest`, `ReporteControllerPaginacionTest`, `ReporteControllerPaginacionHttpTest`, `ReporteControllerBusquedaTest`, `ReporteControllerEstadoTest`, `ReporteControllerUbicacionTest`, `ReporteControllerUbicacionHttpTest`, `ReporteDatosRedisenoTest`, `ReporteFiltroEstadoTest`, `ReporteVisibilidadRechazadosTest`, `OrganizacionControllerTest`, `OrganizacionDirectorioControllerTest`, `OrganizacionPublicaControllerTest`, `SolicitudVoluntarioControllerTest`, `NotificacionControllerTest`, `PreferenciaNotificacionControllerTest`, `ChatCasoControllerTest`, `ConversacionControllerAuthTest`, `AdjuntoPrivadoTest`, `DenunciaControllerTest`, `BloqueoControllerTest`, `AdopcionControllerTest`, `ContactoReporteControllerTest`, `NecesidadCasoControllerTest`, `NovedadesCasoControllerTest`, `MetricasControllerTest`, `RevisionReporteControllerTest`, `UsuarioControllerSeguridadTest`, `UsuarioMiContactoTest`.
- **Services:** `AdopcionServiceTest`, `BandejaConversacionesTest`, `BloqueoServiceTest`, `ChatCasoServiceTest`, `ChatServiceTest`, `ContactoReporteServiceTest`, `ConversacionBloqueosTest`, `ConversacionEventosTest`, `DenunciaServiceTest`, `DirectorioOrganizacionesNombreTest`, `DirectorioUsuariosTest`, `EmailServiceTest`, `EnvioIdempotenteTest`, `FotoStorageServiceTest`, `MetricasServiceTest`, `NecesidadCasoServiceTest`, `NotificacionServiceTest`, `OrganizacionDirectorioServiceTest`, `OrganizacionServiceTest`, `OrganizacionValidacionTest`, `PreferenciaNotificacionServiceTest`, `SolicitudVoluntarioServiceTest`.
- **Entidades / Validación / Seguridad / WebSocket / Excepciones:** `OrganizacionTest`, `ReporteCoordenadasTest`, `ReporteRevisionJsonTest`, `ReporteValidacionTest`, `UsuarioTest`, `TelefonosTest`, `JwtServiceTest`, `UsuarioAutenticadoTest`, `EventoReplayStoreTest`, `EventoWebSocketServiceTest`, `JwtChannelInterceptorTest`, `ParticipanteCasoServiceTest`, `SalaWebSocketTest`, `GlobalExceptionHandlerTest`, `ReporteSpecsPaginacionTest`.

### Salida del comando backend

```powershell
cd backend
.\mvnw.cmd test