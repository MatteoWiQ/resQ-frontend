package com.resq.backend.service;

import com.resq.backend.exception.FotoInvalidaException;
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

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * HU-10: guarda las fotografías de los reportes (y los logos de organizaciones
 * y las fotos del chat del caso).
 *
 * ST-02: los bytes se guardan en el {@link AlmacenArchivos} configurado (la base
 * de datos en produccion), en el espacio {@link AlmacenArchivos#REPORTES}.
 *
 * El formato se valida por el contenido real del archivo (firma de bytes) y no
 * por la extensión ni por el Content-Type que manda el cliente, porque ambos
 * se pueden falsear. El nombre guardado lo genera el servidor (UUID), así que
 * el nombre original del archivo nunca se usa para armar rutas.
 */
@Service
public class FotoStorageService {

    private static final Logger logger = LoggerFactory.getLogger(FotoStorageService.class);

    public enum Formato {
        JPEG("jpg", "image/jpeg"),
        PNG("png", "image/png"),
        WEBP("webp", "image/webp");

        private final String extension;
        private final String contentType;

        Formato(String extension, String contentType) {
            this.extension = extension;
            this.contentType = contentType;
        }

        public String getExtension() {
            return extension;
        }

        public String getContentType() {
            return contentType;
        }
    }

    public static record FotoAlmacenada(Resource recurso, String contentType) {
    }

    private static final Pattern NOMBRE_VALIDO =
            Pattern.compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(jpg|png|webp)$");

    private final AlmacenArchivos almacen;
    private final long maxBytes;

    @Autowired
    public FotoStorageService(AlmacenArchivos almacen,
                              @Value("${resq.fotos.max-bytes:5242880}") long maxBytes) {
        this.almacen = almacen;
        this.maxBytes = maxBytes;
    }

    /** Guarda en una carpeta del disco; lo usan las pruebas y el modo {@code disco}. */
    public FotoStorageService(String directorio, long maxBytes) {
        this(AlmacenDisco.de(AlmacenArchivos.REPORTES, directorio), maxBytes);
    }

    /** Valida y guarda la foto. Devuelve el nombre de archivo generado. */
    public String guardar(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            logger.warn("Carga de foto rechazada: no se recibio archivo");
            throw new FotoInvalidaException(HttpStatus.BAD_REQUEST, "Debes seleccionar una fotografía");
        }
        if (archivo.getSize() > maxBytes) {
            logger.warn("Carga de foto rechazada: {} bytes superan el maximo de {}", archivo.getSize(), maxBytes);
            throw new FotoInvalidaException(HttpStatus.PAYLOAD_TOO_LARGE,
                    "La fotografía supera el tamaño máximo permitido de " + (maxBytes / (1024 * 1024)) + " MB");
        }

        try {
            byte[] cabecera;
            try (InputStream in = archivo.getInputStream()) {
                cabecera = in.readNBytes(12);
            }
            Formato formato = detectarFormato(cabecera).orElseThrow(() -> {
                logger.warn("Carga de foto rechazada: firma de bytes no reconocida como JPG/PNG/WEBP");
                return new FotoInvalidaException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                        "Formato no permitido. Usa una imagen JPG, PNG o WEBP");
            });

            String nombre = UUID.randomUUID() + "." + formato.getExtension();
            almacen.guardar(AlmacenArchivos.REPORTES, nombre, archivo.getBytes(), formato.getContentType());
            logger.info("Foto almacenada como {} ({} bytes, formato {})", nombre, archivo.getSize(), formato);
            return nombre;
        } catch (IOException e) {
            logger.error("No se pudo guardar la fotografia", e);
            throw new UncheckedIOException("No se pudo guardar la fotografía", e);
        }
    }

    /** Devuelve la foto guardada, o vacío si el nombre es inválido o no existe. */
    public Optional<FotoAlmacenada> cargar(String nombre) {
        if (nombre == null || !NOMBRE_VALIDO.matcher(nombre).matches()) {
            return Optional.empty();
        }
        String contentType = nombre.endsWith(".png") ? Formato.PNG.getContentType()
                : nombre.endsWith(".webp") ? Formato.WEBP.getContentType()
                : Formato.JPEG.getContentType();
        try {
            return almacen.leer(AlmacenArchivos.REPORTES, nombre)
                    .map(datos -> new FotoAlmacenada(new ByteArrayResource(datos), contentType));
        } catch (IOException e) {
            logger.error("No se pudo leer la foto {}", nombre, e);
            return Optional.empty();
        }
    }

    /** Borra la foto guardada si existe. Nunca toca archivos fuera del directorio de fotos. */
    public void eliminar(String nombre) {
        if (nombre == null || !NOMBRE_VALIDO.matcher(nombre).matches()) {
            return;
        }
        try {
            almacen.eliminar(AlmacenArchivos.REPORTES, nombre);
        } catch (IOException | RuntimeException ignorado) {
            // La falta de borrado no debe hacer fallar una edición: si el archivo
            // queda huérfano, es un problema menor frente a perder el cambio.
            logger.warn("No se pudo borrar la foto {}: queda huerfana", nombre, ignorado);
        }
    }

    static Optional<Formato> detectarFormato(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return Optional.of(Formato.JPEG);
        }
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A) {
            return Optional.of(Formato.PNG);
        }
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return Optional.of(Formato.WEBP);
        }
        return Optional.empty();
    }
}
