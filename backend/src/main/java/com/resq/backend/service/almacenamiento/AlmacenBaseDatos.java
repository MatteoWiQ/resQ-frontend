package com.resq.backend.service.almacenamiento;

import com.resq.backend.entity.ArchivoAlmacenado;
import com.resq.backend.repository.ArchivoAlmacenadoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;

import java.io.IOException;
import java.util.Optional;

/**
 * ST-02: guarda los archivos en la tabla {@code archivo_almacenado}, en la misma
 * base MySQL del backend. Asi sobreviven a los reinicios y deploys de Render sin
 * contratar un disco ni un servicio externo.
 *
 * Migracion automatica: si un archivo no esta en la base pero si en el disco
 * (archivos subidos antes de ST-02), al pedirlo se copia a la base y se responde
 * con el. Las URLs no cambian.
 */
public class AlmacenBaseDatos implements AlmacenArchivos {

    private static final Logger logger = LoggerFactory.getLogger(AlmacenBaseDatos.class);

    private final ArchivoAlmacenadoRepository repositorio;
    private final AlmacenArchivos respaldo;

    /**
     * @param respaldo almacen anterior de donde se migran los archivos viejos; puede ser null
     */
    public AlmacenBaseDatos(ArchivoAlmacenadoRepository repositorio, AlmacenArchivos respaldo) {
        this.repositorio = repositorio;
        this.respaldo = respaldo;
    }

    @Override
    public void guardar(String espacio, String nombre, byte[] datos, String contentType) {
        repositorio.save(new ArchivoAlmacenado(espacio, nombre, contentType, datos));
    }

    @Override
    public Optional<byte[]> leer(String espacio, String nombre) throws IOException {
        Optional<byte[]> guardado = repositorio.findByEspacioAndNombre(espacio, nombre)
                .map(ArchivoAlmacenado::getDatos);
        if (guardado.isPresent() || respaldo == null) {
            return guardado;
        }
        Optional<byte[]> viejo = respaldo.leer(espacio, nombre);
        viejo.ifPresent(datos -> migrar(espacio, nombre, datos));
        return viejo;
    }

    @Override
    public void eliminar(String espacio, String nombre) throws IOException {
        repositorio.deleteByEspacioAndNombre(espacio, nombre);
        if (respaldo != null) {
            respaldo.eliminar(espacio, nombre);
        }
    }

    private void migrar(String espacio, String nombre, byte[] datos) {
        try {
            repositorio.save(new ArchivoAlmacenado(espacio, nombre, contentTypeDe(nombre), datos));
            logger.info("Archivo {}/{} migrado del disco a la base de datos ({} bytes)", espacio, nombre, datos.length);
        } catch (DataIntegrityViolationException yaMigrado) {
            // Dos peticiones a la vez migraron el mismo archivo: la otra ya lo guardo.
            logger.debug("El archivo {}/{} ya habia sido migrado", espacio, nombre);
        }
    }

    static String contentTypeDe(String nombre) {
        String extension = nombre.substring(nombre.lastIndexOf('.') + 1);
        return switch (extension) {
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            case "webp" -> "image/webp";
            case "gif" -> "image/gif";
            case "pdf" -> "application/pdf";
            default -> "application/octet-stream";
        };
    }
}
