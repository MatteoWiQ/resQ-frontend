# Almacenamiento persistente de archivos (ST-02)

## Problema

Las fotos de reportes, los logos de organizaciones, las fotos del chat del caso y
los adjuntos de los mensajes se guardaban en carpetas del servidor
(`uploads/reportes`, `uploads/mensajes`). Render borra ese disco cada vez que
reemplaza la instancia (deploy, reinicio o al despertar del plan gratuito), así
que los archivos se perdían y en producción aparecían imágenes rotas.

## Solución

Los archivos se guardan en la tabla `archivo_almacenado` de la misma base MySQL
del backend (Aiven). La tabla la crea Hibernate (`ddl-auto=update`).

| Columna | Contenido |
|---|---|
| `espacio` | `reportes` (fotos, logos, chat del caso) o `mensajes` (adjuntos privados) |
| `nombre` | el mismo UUID que ya está en las URLs (`…/fotos/{nombre}`, `…/adjuntos/{nombre}`) |
| `content_type`, `tamano`, `fecha_creacion` | metadatos |
| `datos` | los bytes (`MEDIUMBLOB`, hasta 16 MB; las subidas se limitan a 5 MB) |

- **Las referencias no cambian:** reportes, organizaciones y mensajes siguen
  guardando la misma URL, y los endpoints responden igual.
- **Migración automática:** si se pide un archivo que no está en la base pero sí
  en el disco (subido antes de ST-02), se copia a la base en ese momento. Para
  recuperar los archivos viejos basta con correr el backend una vez en la máquina
  que todavía los tiene y abrir las páginas que los muestran.
- **Adjuntos privados:** siguen sin ser públicos. `GET /api/conversaciones/adjuntos/{nombre}`
  exige sesión y solo responde al emisor o al receptor del mensaje (TT-54). Las
  fotos de reportes siguen siendo públicas, como antes.

## Configuración

| Propiedad | Variable de entorno | Valor por defecto | Uso |
|---|---|---|---|
| `resq.almacenamiento.tipo` | `ALMACENAMIENTO_TIPO` | `bd` | `bd`: base de datos (producción). `disco`: carpetas locales (desarrollo sin base). |
| `resq.fotos.directorio` | `FOTOS_DIR` | `uploads/reportes` | carpeta en modo `disco` y origen de la migración |
| `resq.mensajes.directorio` | `MENSAJES_DIR` | `uploads/mensajes` | carpeta en modo `disco` y origen de la migración |
| `resq.fotos.max-bytes` / `resq.mensajes.max-bytes` | — | `5242880` (5 MB) | tamaño máximo por archivo |

En Render no hace falta configurar nada nuevo: el valor por defecto es `bd`.

## Costos

| Opción | Costo | Comentario |
|---|---|---|
| **Base de datos MySQL (elegida)** | $0 extra | Usa la base que ya tiene el proyecto; no requiere cuentas ni claves nuevas. |
| Disco persistente de Render | desde ~$7/mes (instancia paga) + disco | Render no ofrece discos en el plan gratuito. |
| Amazon S3 | ~$0,023 por GB/mes + transferencia | Requiere cuenta de AWS con tarjeta, bucket y claves. |
| Cloudinary / Supabase Storage | plan gratuito limitado | Requiere cuenta externa y claves en Render. |

**Límite a tener en cuenta:** según la página de precios de Aiven, el plan
gratuito de MySQL tiene **1 GB** de almacenamiento en total (datos + archivos) y
el plan Developer ($5/mes) tiene 8 GB. Con fotos de unos 300 KB entran varios
miles; con fotos de 5 MB, unas 200. Conviene que el frontend reduzca las fotos
antes de subirlas.

**Aviso importante:** Aiven anunció que retira el plan gratuito de MySQL: desde
el 21 de diciembre de 2026 los servicios gratuitos que queden se apagan y se
borran sus datos. Si la base de ResQ está en ese plan, hay que pasarla al plan
Developer o migrarla antes de esa fecha (esto afecta a toda la base, no solo a
los archivos).

## Pruebas

- `AlmacenBaseDatosTest` (H2 en memoria): guardar, leer y borrar; espacios
  separados; migración desde el disco; una foto sigue disponible después de un
  "reinicio" con el disco vacío; adjuntos en la base.
- `AlmacenamientoConfigTest`: elección `bd`/`disco`, error claro con un tipo
  desconocido y que el disco no permita salir de su carpeta.
- `FotoStorageServiceTest`, `AdjuntoPrivadoTest` y el resto de la suite siguen
  pasando sin cambios.
