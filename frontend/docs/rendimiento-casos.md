# Rendimiento de Casos e Inicio (ST-04)

## Medición
Chrome, `npm start`, Network con "Disable cache", sesión iniciada, 23 casos abiertos.
"Antes" es la rama `main`; "después", esta rama.

### Lo que cambió de forma medible
| Métrica (`/casos`) | Antes | Después |
|---|---|---|
| Peticiones a `/api/reportes` al cargar | 1 (todos los casos) | 1 (`pagina=0&tamano=20`) |
| Peticiones al pulsar "Cargar más" varias veces | — | 1 por página (bloqueado mientras carga) |
| Fotos de ejemplo (`caso-0X.jpeg`) | 1.555 kB | ≈ 536 kB (**−66 %**) |
| Imágenes totales | 19 / 1.650 kB | 15 / 591 kB (**−64 %**) |
| Load | 1,41 s | 1,15 s (**−19 %**) |
| CLS | 0,02 | 0,02 |
| Inicio (`/`): `/api/reportes` | todos los abiertos | primera página de 20 |

### LCP
| Muestra | Versión | `/api/reportes` | LCP | LCP − API (frontend) |
|---|---|---|---|---|
| 1 | main | 2,04 s | 4,73 s | 2,69 s |
| 2 | main | 2,86 s | 4,96 s | 2,10 s |
| 3 | rama | 3,54 s | 6,04 s | 2,50 s |
| 4 | rama | 3,34 s | 5,20 s | 1,86 s |

El elemento LCP es el título de la primera tarjeta, que se pinta cuando responde
`/api/reportes`. Esa respuesta tardó entre 2,0 y 3,5 s según el momento (latencia hasta
Aiven y autenticación, hallazgo de ST-03). Descontando ese tiempo, el render del frontend
queda entre 1,9 y 2,7 s en ambas versiones: **con 23 casos la diferencia de LCP está dentro
del ruido**. La paginación evita que la respuesta y el render crezcan con el número de casos.

## Cambios
- **Paginación (ST-01):** `ReporteService.obtenerPagina()` y modelo `Pagina<T>`. Casos pide
  páginas de 20 (`orden=RECIENTES`) con "Cargar más"; el contador usa `totalElementos`.
  Cambiar estado, búsqueda o necesidad vuelve a la primera página. El Inicio pide solo la
  primera página.
- **Peticiones duplicadas:** un filtro nuevo cancela la consulta anterior (`switchMap`) y la
  carga pendiente de "Cargar más"; "Cargar más" no pide otra página mientras hay una en curso;
  no se repiten casos al agregar páginas.
- **Mapa:** los marcadores se rehacen solo cuando cambian los casos visibles; al resaltar o
  seleccionar solo se cambia el ícono de los marcadores afectados.
- **Imágenes:** fotos de ejemplo reducidas a 800 px (JPEG progresivo, mismos nombres); en las
  tarjetas `loading="lazy"`, `decoding="async"` y tamaño fijo; la foto de la vista previa del
  mapa también se carga diferida; si una foto no carga (404) se muestra la huella en lugar de
  la imagen rota.

## Verificación de filtros y mapa
Estado, búsqueda, tipo, animal, necesidad, distancia, "Cargar más", puntos por color,
resaltado al pasar el mouse, vista previa con "Ver caso", "Buscar en esta zona" y foto rota:
revisados a mano y cubiertos por `casos.component.spec.ts`.

## Limitaciones
- Tipo, animal, distancia, "Buscar en esta zona" y los órdenes "Más urgentes"/"Cercanos" se
  aplican en el navegador sobre los casos **ya cargados**. Para que sean exactos sobre todos
  los casos, el backend tendría que aceptar esos filtros (fuera del alcance de ST-04).
- Las fotos que suben los usuarios no se optimizan aquí: requeriría generar miniaturas en el
  backend.
- `main.js` pesa ~1,5 MB porque la medición se hizo con `npm start` (sin minificar); no es
  parte de esta historia.

## Pruebas
- `reporte.service.spec.ts`: `obtenerPagina` envía filtros, página y tamaño.
- `casos.component.spec.ts`: primera página, "Cargar más" sin repetidos, doble clic con una
  sola petición, filtro nuevo vuelve a la página 0, marcadores no se rehacen al resaltar,
  fotos diferidas y foto rota.
- `landing.component.spec.ts`: el Inicio pide la primera página.
- Suite completa: **486 pruebas, 0 fallos**.