package com.resq.backend.service;

import com.github.benmanes.caffeine.cache.Ticker;
import com.resq.backend.config.CacheConfig;
import com.resq.backend.repository.AccesoUsuarioRepository;
import com.resq.backend.repository.OrganizacionRepository;
import com.resq.backend.repository.SolicitudVoluntarioRepository;
import com.resq.backend.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.Duration;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicLong;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * ST-03: las metricas de un periodo se calculan una vez y se recalculan al
 * vencer el TTL. Usa un reloj falso para no esperar 5 minutos reales.
 */
@SpringJUnitConfig({CacheConfig.class, MetricasService.class, MetricasCacheTest.Reloj.class})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
@DisplayName("Cache de metricas (ST-03)")
class MetricasCacheTest {

    static class RelojFalso implements Ticker {
        private final AtomicLong nanos = new AtomicLong();

        @Override
        public long read() {
            return nanos.get();
        }

        void avanzar(Duration tiempo) {
            nanos.addAndGet(tiempo.toNanos());
        }
    }

    static class Reloj {
        @Bean
        RelojFalso ticker() {
            return new RelojFalso();
        }
    }

    @MockBean UsuarioRepository usuarios;
    @MockBean AccesoUsuarioRepository accesos;
    @MockBean SolicitudVoluntarioRepository solicitudes;
    @MockBean OrganizacionRepository organizaciones;

    @Autowired MetricasService servicio;
    @Autowired RelojFalso reloj;

    private final LocalDate desde = LocalDate.of(2026, 11, 1);
    private final LocalDate hasta = LocalDate.of(2026, 11, 30);

    @Test
    @DisplayName("el mismo periodo se calcula una sola vez")
    void mismoPeriodoSeCalculaUnaVez() {
        servicio.calcular(desde, hasta);
        servicio.calcular(desde, hasta);

        verify(usuarios, times(1)).findByFechaRegistroBetween(any(), any());
    }

    @Test
    @DisplayName("al vencer el TTL se recalcula con datos nuevos")
    void alVencerElTtlSeRecalcula() {
        servicio.calcular(desde, hasta);
        reloj.avanzar(CacheConfig.TTL_METRICAS.plusSeconds(1));
        servicio.calcular(desde, hasta);

        verify(usuarios, times(2)).findByFechaRegistroBetween(any(), any());
    }

    @Test
    @DisplayName("antes de vencer el TTL sigue saliendo de la cache")
    void antesDelTtlSigueEnCache() {
        servicio.calcular(desde, hasta);
        reloj.avanzar(CacheConfig.TTL_METRICAS.minusSeconds(1));
        servicio.calcular(desde, hasta);

        verify(usuarios, times(1)).findByFechaRegistroBetween(any(), any());
    }

    @Test
    @DisplayName("periodos distintos no comparten resultado")
    void periodosDistintosNoSeMezclan() {
        servicio.calcular(desde, hasta);
        servicio.calcular(desde, hasta.minusDays(1));

        verify(usuarios, times(2)).findByFechaRegistroBetween(any(), any());
    }
    
}