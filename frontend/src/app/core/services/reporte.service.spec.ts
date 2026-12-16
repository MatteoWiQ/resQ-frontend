import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';

import { ReporteService } from './reporte.service';
import { Pagina } from '../../shared/models/pagina.model';
import { Reporte } from '../../shared/models/reporte.model';

describe('ReporteService.obtenerPagina (ST-04)', () => {
  let servicio: ReporteService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    servicio = TestBed.inject(ReporteService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('pide la pagina con los mismos filtros que el listado completo', () => {
    let recibida: Pagina<Reporte> | undefined;
    servicio
      .obtenerPagina(['PENDIENTE', 'EN_PROCESO'], { busqueda: 'perro', orden: 'RECIENTES', necesidad: 'TRANSPORTE' }, 2, 10)
      .subscribe((p) => (recibida = p));

    const req = http.expectOne((r) => r.url === '/api/reportes');
    expect(req.request.params.get('estado')).toBe('PENDIENTE,EN_PROCESO');
    expect(req.request.params.get('busqueda')).toBe('perro');
    expect(req.request.params.get('orden')).toBe('RECIENTES');
    expect(req.request.params.get('necesidad')).toBe('TRANSPORTE');
    expect(req.request.params.get('pagina')).toBe('2');
    expect(req.request.params.get('tamano')).toBe('10');

    req.flush({ contenido: [], pagina: 2, tamano: 10, totalElementos: 25, totalPaginas: 3, primera: false, ultima: true });
    expect(recibida?.totalElementos).toBe(25);
  });

  it('por defecto pide la primera pagina de 20', () => {
    servicio.obtenerPagina(null).subscribe();
    const req = http.expectOne((r) => r.url === '/api/reportes');
    expect(req.request.params.get('pagina')).toBe('0');
    expect(req.request.params.get('tamano')).toBe('20');
    expect(req.request.params.has('estado')).toBe(false);
    req.flush({ contenido: [], pagina: 0, tamano: 20, totalElementos: 0, totalPaginas: 0, primera: true, ultima: true });
  });
});