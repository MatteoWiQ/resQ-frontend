package com.resq.backend.service;

import com.resq.backend.service.almacenamiento.AlmacenArchivos;
import com.resq.backend.service.almacenamiento.AlmacenDisco;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class AdjuntoMensajeStorageService {

    private static final Logger logger = LoggerFactory.getLogger(AdjuntoMensajeStorageService.class);

    private static final Pattern NOMBRE_VALIDO = Pattern.compile(
            "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.[a-z0-9]{1,10}$");

    private static final Set<String> EXTENSIONES_IMAGEN = Set.of("jpg", "jpeg", "png", "webp", "gif");

    public record AdjuntoGuardado(String nombre, String nombreOriginal, String extension) {
    }

    public record AdjuntoCargado(Resource recurso, String contentType, boolean imagen) {
    }

    private final AlmacenArchivos almacen;
    private final long maxBytes;

    /**
     * ST-02: los bytes van al {@link AlmacenArchivos} configurado (la base de datos
     * en produccion), en el espacio {@link AlmacenArchivos#MENSAJES}. La descarga
     * sigue restringida a emisor y receptor en {@code ConversacionController}.
     */
    @Autowired
    public AdjuntoMensajeStorageService(AlmacenArchivos almacen,
                                        @Value("${resq.mensajes.max-bytes:5242880}") long maxBytes) {
        this.almacen = almacen;
        this.maxBytes = maxBytes;
    }

    /** Guarda en una carpeta del disco; lo usan las pruebas y el modo {@code disco}. */
    public AdjuntoMensajeStorageService(String directorio, long maxBytes) {
        this(AlmacenDisco.de(AlmacenArchivos.MENSAJES, directorio), maxBytes);
    }

    public AdjuntoGuardado guardar(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El archivo esta vacio");
        }
        if (archivo.getSize() > maxBytes) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE,
                    "El archivo supera el maximo permitido de " + (maxBytes / (1024 * 1024)) + " MB");
        }

        String original = archivo.getOriginalFilename();
        String extension = extensionDe(original);
        String nombre = UUID.randomUUID() + "." + extension;

        try {
            almacen.guardar(AlmacenArchivos.MENSAJES, nombre, archivo.getBytes(), contentTypeDe(extension));
        } catch (IOException e) {
            logger.error("No se pudo guardar el adjunto {}", nombre, e);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "No se pudo guardar el archivo adjunto");
        }

        return new AdjuntoGuardado(nombre, original == null || original.isBlank() ? nombre : original, extension);
    }

    public Optional<AdjuntoCargado> cargar(String nombre) {
        if (nombre == null || !NOMBRE_VALIDO.matcher(nombre).matches()) {
            return Optional.empty();
        }
        String extension = extensionDe(nombre);
        boolean imagen = esImagen(extension);
        String contentType = contentTypeDe(extension);
        try {
            return almacen.leer(AlmacenArchivos.MENSAJES, nombre)
                    .map(datos -> new AdjuntoCargado(new ByteArrayResource(datos), contentType, imagen));
        } catch (IOException e) {
            logger.error("No se pudo leer el adjunto {}", nombre, e);
            return Optional.empty();
        }
    }

    public static boolean esImagen(String extension) {
        return EXTENSIONES_IMAGEN.contains(extension);
    }

    private static String extensionDe(String nombre) {
        if (nombre == null) {
            return "bin";
        }
        int punto = nombre.lastIndexOf('.');
        if (punto < 0 || punto == nombre.length() - 1) {
            return "bin";
        }
        String extension = nombre.substring(punto + 1).toLowerCase(Locale.ROOT);
        return extension.matches("[a-z0-9]{1,10}") ? extension : "bin";
    }

    private static String contentTypeDe(String extension) {
        return switch (extension) {
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            case "webp" -> "image/webp";
            case "gif" -> "image/gif";
            default -> "application/octet-stream";
        };
    }
}
