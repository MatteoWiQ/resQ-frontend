# Contrato de paginación de reportes (ST-01)

Los listados de reportes aceptan paginación **opcional**. Si la petición no trae
`pagina` ni `tamano`, la respuesta es la misma de siempre: un arreglo JSON con
todos los reportes. Si trae al menos uno de los dos, la respuesta es una página.

Así los clientes actuales siguen funcionando y el frontend puede pasar a la
versión paginada cuando lo necesite (ST-04).

## Endpoints

| Endpoint | Filtros que se conservan al paginar |
|---|---|
| `GET /api/reportes` | `estado`, `busqueda`, `orden`, `necesidad`; oculta los rechazados |
| `GET /api/reportes/organizacion/{id}` | `estados`, `orden`; mismo permiso (admin o representante) |
| `GET /api/reportes/disponibles` | casos sin organización; oculta los rechazados |
| `GET /api/reportes/usuario/{id}` | reportes del usuario (incluye sus rechazados) |

## Parámetros

| Parámetro | Por defecto | Reglas |
|---|---|---|
| `pagina` | `0` | entero, empieza en 0, no puede ser negativo |
| `tamano` | `20` | entero entre 1 y 50 |

Con `orden=RECIENTES` u `orden=ANTIGUOS` se ordena por fecha de creación; sin
`orden`, por id. En los dos casos el id se usa como desempate, para que un
reporte no aparezca en dos páginas ni se pierda entre ellas.

## Respuesta paginada

```http
GET /api/reportes?estado=PENDIENTE,EN_PROCESO&orden=RECIENTES&pagina=0&tamano=20
```

```json
{
  "contenido": [ { "idReporte": 42, "tipoCaso": "PERDIDA", "...": "..." } ],
  "pagina": 0,
  "tamano": 20,
  "totalElementos": 57,
  "totalPaginas": 3,
  "primera": true,
  "ultima": false
}
```

Una página fuera de rango (por ejemplo `pagina=99`) responde `200` con
`contenido` vacío.

## Errores

Parámetros inválidos responden `400` con el formato de `ApiError`:

```json
{
  "status": 400,
  "message": "Parametros de paginacion invalidos",
  "errors": { "tamano": "debe estar entre 1 y 50" }
}
```

Si `pagina` o `tamano` no son números enteros (por ejemplo `pagina=abc` o
`tamano=1.5`), también responde `400`:

```json
{
  "status": 400,
  "message": "Parametro invalido: pagina",
  "errors": { "pagina": "debe ser un numero entero" }
}
```

Los errores de `estado` y `orden` se validan igual que en el listado sin paginar.

## Implementación

- `PaginaDTO` define la forma de la respuesta.
- `Paginacion` valida `pagina` y `tamano` y arma el `Pageable`.
- `ReporteSpecs` expresa los filtros como `Specification`, para que el filtrado y
  el conteo se hagan en la base de datos y no en memoria.
- `GlobalExceptionHandler` convierte los parámetros con tipo inválido en `400`.
- Pruebas: `ReporteControllerPaginacionTest` (controlador),
  `ReporteControllerPaginacionHttpTest` (parámetros no numéricos por HTTP) y
  `ReporteSpecsPaginacionTest` (filtros y páginas contra H2 en memoria).
