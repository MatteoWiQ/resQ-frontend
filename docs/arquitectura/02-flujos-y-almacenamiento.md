sequenceDiagram
  autonumber
  participant A as Angular (crear-reporte)
  participant P as Netlify / Render
  participant FC as FotoReporteController
  participant FS as FotoStorageService
  participant DISK as uploads/reportes
  participant DB as MySQL

  A->>P: POST /api/reportes/fotos (multipart + JWT)
  P->>FC: Petición autenticada
  FC->>FS: Valida tamaño/tipo y guarda
  FS->>DISK: Archivo con nombre único (UUID)
  FS-->>FC: fotoUrl
  FC-->>A: { fotoUrl }
  A->>P: POST /api/reportes con fotoUrl
  P->>DB: Guarda Reporte
  Note over A,DISK: GET /api/reportes/fotos/** es público<br/>para mostrar imágenes en el landing