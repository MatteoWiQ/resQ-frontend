package com.resq.backend.exception;

import com.resq.backend.dto.ApiError;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler(5_242_880L);

    @Test
    void errorInternoDevuelve500EnLugarDeReenviarAError() {
        var respuesta = handler.handleErrorInterno(new IllegalStateException("fallo de persistencia"));

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(respuesta.getBody()).isEqualTo(
                new ApiError(500, "Error interno del servidor", null));
    }

    @Test
    void parametroConTipoInvalidoDevuelve400() {
        var error = new MethodArgumentTypeMismatchException("1.5", Integer.class, "tamano", null, null);

        var respuesta = handler.handleParametroConTipoInvalido(error);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(respuesta.getBody()).isEqualTo(new ApiError(400, "Parametro invalido: tamano",
                Map.of("tamano", "debe ser un numero entero")));
    }
}
