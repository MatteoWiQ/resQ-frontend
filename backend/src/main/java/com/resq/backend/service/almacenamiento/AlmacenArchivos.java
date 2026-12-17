package com.resq.backend.service.almacenamiento;

import java.io.IOException;
import java.util.Optional;

/**
 * ST-02: donde se guardan los bytes de los archivos subidos.
 *
 * Los servicios de fotos y adjuntos validan el archivo, generan el nombre (UUID)
 * y deciden el {@code espacio}; esta interfaz solo guarda, lee y borra. Hay dos
 * implementaciones: {@link AlmacenBaseDatos} (produccion) y {@link AlmacenDisco}
 * (desarrollo y pruebas). Se elige con {@code resq.almacenamiento.tipo}.
 */
public interface AlmacenArchivos {

    /** Fotos de reportes, logos de organizaciones y fotos del chat del caso. */
    String REPORTES = "reportes";

    /** Adjuntos privados de los mensajes entre usuarios. */
    String MENSAJES = "mensajes";

    void guardar(String espacio, String nombre, byte[] datos, String contentType) throws IOException;

    /** Bytes del archivo, o vacio si no existe. */
    Optional<byte[]> leer(String espacio, String nombre) throws IOException;

    /** Borra el archivo si existe; no falla si no esta. */
    void eliminar(String espacio, String nombre) throws IOException;
}
