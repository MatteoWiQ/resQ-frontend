package com.resq.backend.controller;

import com.resq.backend.exception.GlobalExceptionHandler;
import com.resq.backend.repository.OrganizacionRepository;
import com.resq.backend.repository.ReporteRepository;
import com.resq.backend.repository.SeguimientoCasoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * ST-01 (revision del PR #64): los parametros de paginacion llegan como texto en
 * la URL. Si no son numeros enteros, Spring no puede convertirlos y la respuesta
 * tiene que ser 400 con ApiError, no 500.
 */
@DisplayName("Paginacion de reportes por HTTP: parametros no numericos responden 400")
class ReporteControllerPaginacionHttpTest {

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        ReporteController controller = new ReporteController(mock(ReporteRepository.class),
                mock(OrganizacionRepository.class), mock(SeguimientoCasoRepository.class));
        mvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler(5_242_880L))
                .build();
    }

    @ParameterizedTest(name = "{0}?{1}={2} -> 400")
    @CsvSource({
            "/api/reportes,                  pagina, abc",
            "/api/reportes,                  tamano, 1.5",
            "/api/reportes/disponibles,      pagina, x",
            "/api/reportes/usuario/10,       tamano, diez",
            "/api/reportes/organizacion/5,   pagina, 1e3"
    })
    void parametroNoNumericoResponde400(String ruta, String parametro, String valor) throws Exception {
        mvc.perform(get(ruta).param(parametro, valor))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Parametro invalido: " + parametro))
                .andExpect(jsonPath("$.errors." + parametro).value("debe ser un numero entero"));
    }
}
