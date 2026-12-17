package com.resq.backend.service.almacenamiento;

import com.resq.backend.config.AlmacenamientoConfig;
import com.resq.backend.repository.ArchivoAlmacenadoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

@DisplayName("Almacenamiento configurable y disco seguro (ST-02)")
class AlmacenamientoConfigTest {

    private final AlmacenamientoConfig config = new AlmacenamientoConfig();
    private final ArchivoAlmacenadoRepository repositorio = mock(ArchivoAlmacenadoRepository.class);

    @TempDir
    Path tmp;

    private AlmacenArchivos crear(String tipo) {
        return config.almacenArchivos(tipo, tmp.resolve("r").toString(), tmp.resolve("m").toString(), repositorio);
    }

    @Test
    @DisplayName("por defecto y con tipo=bd usa la base de datos")
    void baseDeDatos() {
        assertThat(crear("bd")).isInstanceOf(AlmacenBaseDatos.class);
        assertThat(crear(null)).isInstanceOf(AlmacenBaseDatos.class);
        assertThat(crear(" BD ")).isInstanceOf(AlmacenBaseDatos.class);
    }

    @Test
    @DisplayName("con tipo=disco usa las carpetas locales")
    void disco() {
        assertThat(crear("disco")).isInstanceOf(AlmacenDisco.class);
    }

    @Test
    @DisplayName("un tipo desconocido detiene el arranque con un mensaje claro")
    void tipoDesconocido() {
        assertThatThrownBy(() -> crear("s3"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("resq.almacenamiento.tipo");
    }

    @Test
    @DisplayName("el disco no permite salir de la carpeta del espacio")
    void discoNoSaleDeSuCarpeta() throws Exception {
        AlmacenDisco disco = new AlmacenDisco(Map.of(AlmacenArchivos.REPORTES, tmp.resolve("r").toString()));

        assertThatThrownBy(() -> disco.guardar(AlmacenArchivos.REPORTES, "../fuera.png", new byte[]{1}, "image/png"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> disco.guardar("otro", "a.png", new byte[]{1}, "image/png"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(disco.leer("otro", "a.png")).isEmpty();
        assertThat(tmp.resolve("fuera.png")).doesNotExist();
    }
}
