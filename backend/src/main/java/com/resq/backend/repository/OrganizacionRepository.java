package com.resq.backend.repository;

import com.resq.backend.config.CacheConfig;
import com.resq.backend.entity.Organizacion;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrganizacionRepository extends JpaRepository<Organizacion, Long> {

    Optional<Organizacion> findByIdRepresentante(Long idRepresentante);

    Optional<Organizacion> findByEmailIgnoreCase(String email);

    boolean existsByIdRepresentante(Long idRepresentante);

    boolean existsByEmailIgnoreCase(String email);

    // HU-29: el directorio solo expone organizaciones verificadas por un administrador.
    // ST-03: es publica y cambia poco. Se cachea aca (y no en el servicio) para que
    // los filtros por tipo, zona y nombre se sigan aplicando sobre la lista cacheada.
    @Cacheable(CacheConfig.ORGANIZACIONES_VERIFICADAS)
    List<Organizacion> findByEstadoVerificacion(String estadoVerificacion);

    // HU-34: organizaciones que ya existian al cierre de un periodo.
    List<Organizacion> findByFechaRegistroLessThanEqualOrFechaRegistroIsNull(LocalDateTime hasta);
}