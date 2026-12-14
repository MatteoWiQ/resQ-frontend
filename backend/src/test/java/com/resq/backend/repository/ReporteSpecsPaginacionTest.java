package com.resq.backend.repository;

import com.resq.backend.entity.EstadoRevision;
import com.resq.backend.entity.Reporte;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.TestPropertySource;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * ST-01: comprueba contra una base H2 en memoria que los filtros de
 * {@link ReporteSpecs} y la paginacion se resuelven en la consulta: el total
 * cuenta solo lo filtrado y las paginas no repiten ni pierden reportes.
 */
@DataJpaTest
@TestPropertySource(properties = {
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@DisplayName("ReporteSpecs: filtros y paginacion en la base de datos (ST-01)")
class ReporteSpecsPaginacionTest {

    @Autowired
    private ReporteRepository repositorio;

    private final LocalDateTime base = LocalDateTime.of(2026, 12, 1, 10, 0);

    private Reporte guardar(String estado, String revision, String descripcion, Long idOrganizacion,
                            long idUsuario, int minutos) {
        Reporte reporte = new Reporte();
        reporte.setIdUsuario(idUsuario);
        reporte.setTipoCaso("PERDIDA");
        reporte.setDescripcion(descripcion);
        reporte.setEstado(estado);
        reporte.setEstadoRevision(revision);
        reporte.setIdOrganizacion(idOrganizacion);
        reporte.setFechaCreacion(base.plusMinutes(minutos));
        return repositorio.save(reporte);
    }

    @BeforeEach
    void datos() {
        // 12 pendientes visibles (uno sin revision), 3 en proceso de la organizacion 7,
        // 2 rechazados que nunca deben aparecer.
        for (int i = 0; i < 12; i++) {
            guardar("PENDIENTE", i == 0 ? null : EstadoRevision.APROBADO,
                    i % 3 == 0 ? "Perro herido " + i : "Gato perdido " + i, null, 10L + (i % 2), i);
        }
        for (int i = 0; i < 3; i++) {
            guardar("EN_PROCESO", EstadoRevision.APROBADO, "Caso tomado " + i, 7L, 20L, 100 + i);
        }
        guardar("PENDIENTE", EstadoRevision.RECHAZADO, "Perro rechazado", null, 10L, 200);
        guardar("PENDIENTE", EstadoRevision.RECHAZADO, "Spam", null, 11L, 201);
    }

    @Test
    @DisplayName("visibles excluye rechazados y cuenta el total sin ellos")
    void visiblesExcluyeRechazados() {
        Page<Reporte> pagina = repositorio.findAll(ReporteSpecs.visibles(),
                PageRequest.of(0, 5, Sort.by("idReporte")));

        assertThat(pagina.getTotalElements()).isEqualTo(15);
        assertThat(pagina.getTotalPages()).isEqualTo(3);
        assertThat(pagina.getContent()).hasSize(5)
                .noneMatch(r -> EstadoRevision.RECHAZADO.equals(r.getEstadoRevision()));
    }

    @Test
    @DisplayName("recorrer todas las paginas devuelve cada reporte una sola vez")
    void paginasSinRepetidosNiHuecos() {
        List<Long> vistos = new java.util.ArrayList<>();
        Page<Reporte> pagina;
        int numero = 0;
        do {
            pagina = repositorio.findAll(ReporteSpecs.visibles(), PageRequest.of(numero++, 4,
                    Sort.by(Sort.Direction.DESC, "fechaCreacion").and(Sort.by("idReporte"))));
            pagina.forEach(r -> vistos.add(r.getIdReporte()));
        } while (pagina.hasNext());

        assertThat(vistos).hasSize(15).doesNotHaveDuplicates();
    }

    @Test
    @DisplayName("combina estado y texto como el listado sin paginar")
    void estadoYTexto() {
        Page<Reporte> pagina = repositorio.findAll(
                ReporteSpecs.visibles()
                        .and(ReporteSpecs.estadoEn(List.of("PENDIENTE")))
                        .and(ReporteSpecs.contieneTexto("PERRO")),
                PageRequest.of(0, 10, Sort.by("idReporte")));

        // "Perro herido" con i = 0, 3, 6, 9; el rechazado no cuenta.
        assertThat(pagina.getTotalElements()).isEqualTo(4);
        assertThat(pagina.getContent()).allMatch(r -> r.getDescripcion().startsWith("Perro herido"));
    }

    @Test
    @DisplayName("filtra por organizacion, sin organizacion, usuario e ids")
    void otrosFiltros() {
        assertThat(repositorio.findAll(ReporteSpecs.deOrganizacion(7L), PageRequest.of(0, 10))
                .getTotalElements()).isEqualTo(3);
        assertThat(repositorio.findAll(ReporteSpecs.sinOrganizacion().and(ReporteSpecs.visibles()),
                PageRequest.of(0, 10)).getTotalElements()).isEqualTo(12);
        // El autor ve tambien sus rechazados.
        assertThat(repositorio.findAll(ReporteSpecs.deUsuario(10L), PageRequest.of(0, 50))
                .getTotalElements()).isEqualTo(7);

        Long primero = repositorio.findAll(Sort.by("idReporte")).get(0).getIdReporte();
        assertThat(repositorio.findAll(ReporteSpecs.idEn(Set.of(primero)), PageRequest.of(0, 10))
                .getContent()).extracting(Reporte::getIdReporte).containsExactly(primero);
        assertThat(repositorio.findAll(ReporteSpecs.idEn(Set.of()), PageRequest.of(0, 10))
                .getTotalElements()).isZero();
    }
}
