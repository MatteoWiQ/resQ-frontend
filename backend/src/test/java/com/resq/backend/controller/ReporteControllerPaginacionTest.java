package com.resq.backend.controller;

import com.resq.backend.dto.ApiError;
import com.resq.backend.dto.PaginaDTO;
import com.resq.backend.entity.Reporte;
import com.resq.backend.repository.OrganizacionRepository;
import com.resq.backend.repository.ReporteRepository;
import com.resq.backend.repository.SeguimientoCasoRepository;
import com.resq.backend.security.TestSecurityContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("ReporteController: paginacion de los listados (ST-01)")
class ReporteControllerPaginacionTest {

    private ReporteRepository reporteRepository;
    private ReporteController controller;

    @BeforeEach
    void setUp() {
        reporteRepository = mock(ReporteRepository.class);
        controller = new ReporteController(reporteRepository,
                mock(OrganizacionRepository.class), mock(SeguimientoCasoRepository.class));
    }

    @AfterEach
    void limpiar() {
        TestSecurityContext.clear();
    }

    private static Reporte reporte(long id) {
        Reporte reporte = new Reporte();
        reporte.setIdReporte(id);
        reporte.setIdUsuario(10L);
        reporte.setTipoCaso("PERDIDA");
        reporte.setEstado("PENDIENTE");
        return reporte;
    }

    @SuppressWarnings("unchecked")
    private void responderPagina(List<Reporte> contenido, long total) {
        when(reporteRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenAnswer(inv -> new PageImpl<>(contenido, inv.getArgument(1, Pageable.class), total));
    }

    @SuppressWarnings("unchecked")
    private Pageable pageableUsado() {
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(reporteRepository).findAll(any(Specification.class), captor.capture());
        return captor.getValue();
    }

    @SuppressWarnings("unchecked")
    private static PaginaDTO<Reporte> pagina(ResponseEntity<?> respuesta) {
        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(respuesta.getBody()).isInstanceOf(PaginaDTO.class);
        return (PaginaDTO<Reporte>) respuesta.getBody();
    }

    private static ApiError error(ResponseEntity<?> respuesta) {
        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(respuesta.getBody()).isInstanceOf(ApiError.class);
        return (ApiError) respuesta.getBody();
    }

    @Test
    @DisplayName("sin pagina ni tamano responde la lista completa como antes")
    @SuppressWarnings("unchecked")
    void sinParametrosNoPagina() {
        when(reporteRepository.findAll()).thenReturn(List.of(reporte(1), reporte(2)));

        ResponseEntity<?> respuesta = controller.obtenerReportes(null, null, null, null, null, null);

        assertThat(respuesta.getBody()).isInstanceOf(List.class);
        assertThat((List<Reporte>) respuesta.getBody()).hasSize(2);
        verify(reporteRepository, never()).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    @DisplayName("con solo pagina usa el tamano por defecto (20) y ordena por id")
    void paginaConValoresPorDefecto() {
        responderPagina(List.of(reporte(1), reporte(2)), 2);

        PaginaDTO<Reporte> pagina = pagina(controller.obtenerReportes(null, null, null, null, 0, null));

        Pageable usado = pageableUsado();
        assertThat(usado.getPageNumber()).isZero();
        assertThat(usado.getPageSize()).isEqualTo(Paginacion.TAMANO_POR_DEFECTO);
        assertThat(usado.getSort()).isEqualTo(Sort.by(Sort.Direction.ASC, "idReporte"));
        assertThat(pagina.contenido()).hasSize(2);
        assertThat(pagina.totalElementos()).isEqualTo(2);
        assertThat(pagina.totalPaginas()).isEqualTo(1);
        assertThat(pagina.primera()).isTrue();
        assertThat(pagina.ultima()).isTrue();
    }

    @Test
    @DisplayName("respeta pagina, tamano y orden, con el id como desempate")
    void respetaPaginaTamanoYOrden() {
        responderPagina(List.of(reporte(11), reporte(12), reporte(13), reporte(14), reporte(15)), 23);

        PaginaDTO<Reporte> pagina = pagina(controller.obtenerReportes(
                "PENDIENTE,EN_PROCESO", "perro", "RECIENTES", null, 2, 5));

        Pageable usado = pageableUsado();
        assertThat(usado).isEqualTo(PageRequest.of(2, 5,
                Sort.by(Sort.Direction.DESC, "fechaCreacion").and(Sort.by(Sort.Direction.ASC, "idReporte"))));
        assertThat(pagina.pagina()).isEqualTo(2);
        assertThat(pagina.tamano()).isEqualTo(5);
        assertThat(pagina.totalElementos()).isEqualTo(23);
        assertThat(pagina.totalPaginas()).isEqualTo(5);
        assertThat(pagina.primera()).isFalse();
        assertThat(pagina.ultima()).isFalse();
    }

    @Test
    @DisplayName("rechaza tamano mayor al maximo, tamano 0 y pagina negativa")
    void rechazaParametrosInvalidos() {
        assertThat(error(controller.obtenerReportes(null, null, null, null, 0, 51)).errors())
                .containsKey("tamano");
        assertThat(error(controller.obtenerReportes(null, null, null, null, 0, 0)).errors())
                .containsKey("tamano");
        assertThat(error(controller.obtenerReportes(null, null, null, null, -1, 10)).errors())
                .containsKey("pagina");
        verify(reporteRepository, never()).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    @DisplayName("al paginar sigue validando estado y orden")
    void validaEstadoYOrdenAlPaginar() {
        assertThat(error(controller.obtenerReportes("INVENTADO", null, null, null, 0, 10)).errors())
                .containsKey("estado");
        assertThat(error(controller.obtenerReportes(null, null, "ALEATORIO", null, 0, 10)).errors())
                .containsKey("orden");
    }

    @Test
    @DisplayName("casos disponibles: lista sin parametros y pagina con ellos")
    @SuppressWarnings("unchecked")
    void disponiblesPaginados() {
        when(reporteRepository.findByIdOrganizacionIsNull()).thenReturn(List.of(reporte(1)));
        assertThat(controller.obtenerDisponibles(null, null).getBody()).isInstanceOf(List.class);

        responderPagina(List.of(reporte(1)), 1);
        PaginaDTO<Reporte> pagina = pagina(controller.obtenerDisponibles(0, 10));

        assertThat(pagina.contenido()).hasSize(1);
        assertThat(pageableUsado().getPageSize()).isEqualTo(10);
    }

    @Test
    @DisplayName("reportes de un usuario: lista sin parametros y pagina con ellos")
    void usuarioPaginado() {
        when(reporteRepository.findByIdUsuario(10L)).thenReturn(List.of(reporte(1), reporte(2)));
        assertThat(controller.obtenerReportesPorUsuario(10L, null, null).getBody()).isInstanceOf(List.class);

        responderPagina(List.of(reporte(2)), 2);
        PaginaDTO<Reporte> pagina = pagina(controller.obtenerReportesPorUsuario(10L, 1, 1));

        assertThat(pagina.pagina()).isEqualTo(1);
        assertThat(pagina.totalPaginas()).isEqualTo(2);
        assertThat(pagina.ultima()).isTrue();
        assertThat(error(controller.obtenerReportesPorUsuario(10L, 0, 100)).errors()).containsKey("tamano");
    }

    @Test
    @DisplayName("casos de una organizacion: pagina para el admin y mantiene el 403 sin permiso")
    void organizacionPaginadaYConPermiso() {
        assertThat(controller.obtenerPorOrganizacion(5L, null, null, 0, 10).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        TestSecurityContext.authenticateAs(1L, "ADMIN");
        responderPagina(List.of(reporte(3)), 1);

        PaginaDTO<Reporte> pagina = pagina(controller.obtenerPorOrganizacion(5L, "EN_PROCESO", "ANTIGUOS", 0, 10));

        assertThat(pagina.contenido()).hasSize(1);
        assertThat(pageableUsado().getSort()).isEqualTo(
                Sort.by(Sort.Direction.ASC, "fechaCreacion").and(Sort.by(Sort.Direction.ASC, "idReporte")));
    }
}
