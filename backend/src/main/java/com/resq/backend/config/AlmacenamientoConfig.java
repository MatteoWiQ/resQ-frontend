package com.resq.backend.config;

import com.resq.backend.repository.ArchivoAlmacenadoRepository;
import com.resq.backend.service.almacenamiento.AlmacenArchivos;
import com.resq.backend.service.almacenamiento.AlmacenBaseDatos;
import com.resq.backend.service.almacenamiento.AlmacenDisco;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Locale;
import java.util.Map;

/**
 * ST-02: elige donde se guardan los archivos subidos.
 *
 * <ul>
 *   <li>{@code resq.almacenamiento.tipo=bd} (por defecto): tabla
 *       {@code archivo_almacenado} de la base de datos; persiste en Render.</li>
 *   <li>{@code resq.almacenamiento.tipo=disco}: carpetas locales
 *       ({@code resq.fotos.directorio} y {@code resq.mensajes.directorio}).</li>
 * </ul>
 * En modo {@code bd} las carpetas se usan como respaldo de lectura para migrar
 * los archivos que se subieron antes.
 */
@Configuration
public class AlmacenamientoConfig {

    private static final Logger logger = LoggerFactory.getLogger(AlmacenamientoConfig.class);

    @Bean
    public AlmacenArchivos almacenArchivos(
            @Value("${resq.almacenamiento.tipo:bd}") String tipo,
            @Value("${resq.fotos.directorio:uploads/reportes}") String directorioFotos,
            @Value("${resq.mensajes.directorio:uploads/mensajes}") String directorioMensajes,
            ArchivoAlmacenadoRepository repositorio) {
        AlmacenDisco disco = new AlmacenDisco(Map.of(
                AlmacenArchivos.REPORTES, directorioFotos,
                AlmacenArchivos.MENSAJES, directorioMensajes));

        String elegido = tipo == null ? "bd" : tipo.trim().toLowerCase(Locale.ROOT);
        switch (elegido) {
            case "disco" -> {
                logger.info("Almacenamiento de archivos: disco ({}, {})", directorioFotos, directorioMensajes);
                return disco;
            }
            case "bd" -> {
                logger.info("Almacenamiento de archivos: base de datos (con migracion desde el disco)");
                return new AlmacenBaseDatos(repositorio, disco);
            }
            default -> throw new IllegalStateException(
                    "resq.almacenamiento.tipo debe ser 'bd' o 'disco', no '" + tipo + "'");
        }
    }
}
