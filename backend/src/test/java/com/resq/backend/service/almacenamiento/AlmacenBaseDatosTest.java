package com.resq.backend.service.almacenamiento;

import com.resq.backend.repository.ArchivoAlmacenadoRepository;
import com.resq.backend.service.AdjuntoMensajeStorageService;
import com.resq.backend.service.FotoStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * ST-02: los archivos se guardan en la base (H2 en memoria en la prueba) y no
 * dependen del disco del servidor, que Render borra al reemplazar la instancia.
 */
@DataJpaTest
@TestPropertySource(properties = {
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@DisplayName("AlmacenBaseDatos: archivos persistentes en la base de datos (ST-02)")
class AlmacenBaseDatosTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3, 4};
    private static final String NOMBRE = "0f8fad5b-d9cb-469f-a165-70867728950e.png";

    @Autowired
    private ArchivoAlmacenadoRepository repositorio;

    @TempDir
    Path disco;

    private AlmacenDisco almacenDisco;
    private AlmacenBaseDatos almacen;

    @BeforeEach
    void setUp() {
        almacenDisco = new AlmacenDisco(Map.of(
                AlmacenArchivos.REPORTES, disco.resolve("reportes").toString(),
                AlmacenArchivos.MENSAJES, disco.resolve("mensajes").toString()));
        almacen = new AlmacenBaseDatos(repositorio, almacenDisco);
    }

    @Test
    @DisplayName("guarda, lee y borra en la base sin escribir en el disco")
    void guardaLeeYBorraEnLaBase() throws Exception {
        almacen.guardar(AlmacenArchivos.REPORTES, NOMBRE, PNG, "image/png");

        assertThat(almacen.leer(AlmacenArchivos.REPORTES, NOMBRE)).hasValue(PNG);
        assertThat(repositorio.findByEspacioAndNombre(AlmacenArchivos.REPORTES, NOMBRE))
                .hasValueSatisfying(a -> {
                    assertThat(a.getContentType()).isEqualTo("image/png");
                    assertThat(a.getTamano()).isEqualTo(PNG.length);
                    assertThat(a.getFechaCreacion()).isNotNull();
                });
        assertThat(disco.resolve("reportes")).doesNotExist();

        almacen.eliminar(AlmacenArchivos.REPORTES, NOMBRE);
        assertThat(almacen.leer(AlmacenArchivos.REPORTES, NOMBRE)).isEmpty();
    }

    @Test
    @DisplayName("los espacios no se mezclan: un adjunto no se lee como foto")
    void espaciosSeparados() throws Exception {
        almacen.guardar(AlmacenArchivos.MENSAJES, NOMBRE, PNG, "image/png");

        assertThat(almacen.leer(AlmacenArchivos.REPORTES, NOMBRE)).isEmpty();
        assertThat(almacen.leer(AlmacenArchivos.MENSAJES, NOMBRE)).hasValue(PNG);
    }

    @Test
    @DisplayName("migra un archivo viejo del disco a la base la primera vez que se pide")
    void migraDesdeElDisco() throws Exception {
        almacenDisco.guardar(AlmacenArchivos.REPORTES, NOMBRE, PNG, "image/png");
        assertThat(repositorio.existsByEspacioAndNombre(AlmacenArchivos.REPORTES, NOMBRE)).isFalse();

        assertThat(almacen.leer(AlmacenArchivos.REPORTES, NOMBRE)).hasValue(PNG);
        assertThat(repositorio.findByEspacioAndNombre(AlmacenArchivos.REPORTES, NOMBRE))
                .hasValueSatisfying(a -> assertThat(a.getContentType()).isEqualTo("image/png"));

        // Aunque el disco se borre (reinicio de Render), el archivo sigue disponible.
        Files.delete(disco.resolve("reportes").resolve(NOMBRE));
        assertThat(almacen.leer(AlmacenArchivos.REPORTES, NOMBRE)).hasValue(PNG);
        assertThat(repositorio.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("un archivo que no esta en ningun lado devuelve vacio")
    void inexistente() throws Exception {
        assertThat(almacen.leer(AlmacenArchivos.REPORTES, NOMBRE)).isEmpty();
        assertThat(repositorio.count()).isZero();
    }

    @Test
    @DisplayName("una foto subida sigue disponible despues de un reinicio del servidor")
    void fotoSobreviveAlReinicio() {
        FotoStorageService antes = new FotoStorageService(almacen, 5_242_880L);
        String nombre = antes.guardar(new MockMultipartFile("foto", "perro.png", "image/png", PNG));

        // "Reinicio": servicio nuevo, disco vacio, misma base de datos.
        FotoStorageService despues = new FotoStorageService(new AlmacenBaseDatos(repositorio, null), 5_242_880L);

        assertThat(despues.cargar(nombre)).hasValueSatisfying(foto -> {
            assertThat(foto.contentType()).isEqualTo("image/png");
            try {
                assertThat(foto.recurso().getContentAsByteArray()).isEqualTo(PNG);
            } catch (java.io.IOException e) {
                throw new AssertionError(e);
            }
        });
    }

    @Test
    @DisplayName("un adjunto de mensaje se guarda en la base con su tipo")
    void adjuntoEnLaBase() {
        AdjuntoMensajeStorageService adjuntos = new AdjuntoMensajeStorageService(almacen, 5_242_880L);
        var guardado = adjuntos.guardar(new MockMultipartFile("archivo", "informe.pdf", "application/pdf",
                new byte[]{'%', 'P', 'D', 'F'}));

        assertThat(repositorio.findByEspacioAndNombre(AlmacenArchivos.MENSAJES, guardado.nombre()))
                .hasValueSatisfying(a -> assertThat(a.getContentType()).isEqualTo("application/octet-stream"));
        assertThat(adjuntos.cargar(guardado.nombre())).hasValueSatisfying(a -> assertThat(a.imagen()).isFalse());
    }
}
