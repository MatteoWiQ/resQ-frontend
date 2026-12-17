package com.resq.backend.repository;

import com.resq.backend.entity.ArchivoAlmacenado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** ST-02: archivos subidos guardados en la base de datos. */
public interface ArchivoAlmacenadoRepository extends JpaRepository<ArchivoAlmacenado, Long> {

    Optional<ArchivoAlmacenado> findByEspacioAndNombre(String espacio, String nombre);

    boolean existsByEspacioAndNombre(String espacio, String nombre);

    @Transactional
    long deleteByEspacioAndNombre(String espacio, String nombre);
}
