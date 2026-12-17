package com.resq.backend.service.almacenamiento;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.Optional;

/**
 * ST-02: guarda los archivos en carpetas del disco, una por espacio. Es el
 * comportamiento que el backend tenia antes; sirve para desarrollo, pruebas y
 * como respaldo de lectura de {@link AlmacenBaseDatos} (archivos viejos).
 *
 * En Render no sirve como almacenamiento final: el disco se borra al reemplazar
 * la instancia.
 */
public class AlmacenDisco implements AlmacenArchivos {

    private final Map<String, Path> directorios;

    public AlmacenDisco(Map<String, String> directorios) {
        this.directorios = directorios.entrySet().stream().collect(java.util.stream.Collectors.toUnmodifiableMap(
                Map.Entry::getKey, e -> Paths.get(e.getValue()).toAbsolutePath().normalize()));
    }

    /** Almacen de un solo espacio, usado por los constructores de prueba de los servicios. */
    public static AlmacenDisco de(String espacio, String directorio) {
        return new AlmacenDisco(Map.of(espacio, directorio));
    }

    @Override
    public void guardar(String espacio, String nombre, byte[] datos, String contentType) throws IOException {
        Path directorio = directorio(espacio);
        Files.createDirectories(directorio);
        Files.write(ruta(directorio, nombre), datos);
    }

    @Override
    public Optional<byte[]> leer(String espacio, String nombre) throws IOException {
        Path directorio = directorios.get(espacio);
        if (directorio == null) {
            return Optional.empty();
        }
        Path ruta = ruta(directorio, nombre);
        return Files.isReadable(ruta) ? Optional.of(Files.readAllBytes(ruta)) : Optional.empty();
    }

    @Override
    public void eliminar(String espacio, String nombre) throws IOException {
        Path directorio = directorios.get(espacio);
        if (directorio != null) {
            Files.deleteIfExists(ruta(directorio, nombre));
        }
    }

    private Path directorio(String espacio) {
        Path directorio = directorios.get(espacio);
        if (directorio == null) {
            throw new IllegalArgumentException("Espacio de archivos desconocido: " + espacio);
        }
        return directorio;
    }

    /** Nunca permite salir de la carpeta del espacio, aunque el nombre ya venga validado. */
    private static Path ruta(Path directorio, String nombre) {
        Path ruta = directorio.resolve(nombre).normalize();
        if (!ruta.startsWith(directorio) || !ruta.getParent().equals(directorio)) {
            throw new IllegalArgumentException("Nombre de archivo invalido: " + nombre);
        }
        return ruta;
    }
}
