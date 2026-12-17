/**
 * ST-04: respuesta paginada del backend (PaginaDTO de ST-01).
 * Ver backend/docs/paginacion-reportes.md.
 */
export interface Pagina<T> {
  contenido: T[];
  pagina: number;
  tamano: number;
  totalElementos: number;
  totalPaginas: number;
  primera: boolean;
  ultima: boolean;
}

/** Tamano de pagina por defecto para los listados de casos (el backend acepta 1 a 50). */
export const TAMANO_PAGINA_CASOS = 20;