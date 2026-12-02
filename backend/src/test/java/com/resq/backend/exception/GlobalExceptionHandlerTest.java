package com.resq.backend.exception;

import com.resq.backend.dto.ApiError;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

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
}
