# Rendimiento y caché (ST-03)

## Medición

50 peticiones por endpoint contra el backend local (base en Aiven), después de una petición de calentamiento.

| Endpoint | Antes (prom / p95) | Después (prom / p95) | Mejora |
|---|---|---|---|
| `GET /api/organizaciones/publicas` | 228,2 / 244,8 ms | 7,1 / 12,0 ms | −97 % |
| `GET /api/organizaciones` (con sesión) | 1.574,3 / 1.601,6 ms | 1.368,0 / 1.416,7 ms | −13 % |
| `GET /api/metricas` (admin, 46 días) | 3.822,0 / 3.904,7 ms | 1.370,3 / 1.426,5 ms | −64 % |

**Hallazgo:** los endpoints con sesión tardan ~1,3 s aunque la consulta salga de la caché.
Ese tiempo es de la autenticación: el filtro JWT consulta al usuario en la base en cada
petición. Queda como mejora futura (fuera del alcance de ST-03).

## Qué se cachea

| Caché | Qué guarda | Expiración | Invalidación |
|---|---|---|---|
| `organizacionesVerificadas` | Lista de organizaciones VERIFICADAS (`OrganizacionRepository.findByEstadoVerificacion`) | 10 min | Se vacía al registrar o editar una organización (`@CacheEvict` en `OrganizacionService`) |
| `metricas` | Resultado de `MetricasService.calcular` por periodo (`desde_hasta`) | 5 min | Solo por tiempo |

- Los filtros del directorio (tipo, zona, nombre) se aplican sobre la lista cacheada.
- Las métricas cambian con cada login o registro; invalidarlas en cada evento anularía la caché.
  Se acepta un desfase de hasta 5 minutos.
- La verificación de organizaciones se cambia directo en la base (no hay endpoint), así que ahí
  solo actúa la expiración de 10 minutos.
- La configuración está en `config/CacheConfig.java` (Caffeine, en memoria).

## Qué no se cachea (datos privados)

No se cachean datos de un usuario concreto: su organización (`/representante/{id}`), el contacto
de un reporte, notificaciones, chat, `/usuarios/me` ni los reportes de un usuario.

Todas las respuestas de la API llevan `Cache-Control: no-store` (por defecto de Spring Security),
así que ni el navegador ni el proxy de Netlify guardan datos. `/api/metricas` lo declara además
de forma explícita. La caché vive solo en el servidor.

## Limitaciones

- La caché es en memoria: se pierde al reiniciar y no se comparte entre instancias.
- Render free tiene una sola instancia, así que no hay riesgo de cachés desincronizadas.

## Pruebas

- `OrganizacionCacheTest` (H2): la segunda consulta sale de la caché; editar y registrar
  actualizan el directorio.
- `MetricasCacheTest` (reloj falso): un periodo se calcula una vez, se recalcula al vencer el
  TTL y periodos distintos no se mezclan.