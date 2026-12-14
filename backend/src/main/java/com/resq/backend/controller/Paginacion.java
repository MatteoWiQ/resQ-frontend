package com.resq.backend.controller;

import com.resq.backend.dto.ApiError;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * ST-01: lectura y validacion de los parametros {@code pagina} y {@code tamano}
 * de los listados de reportes.
 *
 * La paginacion es opcional: si la peticion no trae ninguno de los dos, el
 * listado responde como antes (lista completa). Si trae al menos uno, se pagina
 * y el que falta toma su valor por defecto.
 */
final class Paginacion {

    static final int PAGINA_POR_DEFECTO = 0;
    static final int TAMANO_POR_DEFECTO = 20;
    static final int TAMANO_MAXIMO = 50;

    private Paginacion() {
    }

    /** Indica si la peticion pidio un listado paginado. */
    static boolean pedida(Integer pagina, Integer tamano) {
        return pagina != null || tamano != null;
    }

    /**
     * Devuelve un 400 con el detalle si {@code pagina} o {@code tamano} no son
     * validos, o {@code null} si se puede paginar.
     */
    static ResponseEntity<ApiError> validar(Integer pagina, Integer tamano) {
        Map<String, String> errores = new LinkedHashMap<>();
        if (pagina != null && pagina < 0) {
            errores.put("pagina", "debe ser 0 o mayor");
        }
        if (tamano != null && (tamano < 1 || tamano > TAMANO_MAXIMO)) {
            errores.put("tamano", "debe estar entre 1 y " + TAMANO_MAXIMO);
        }
        if (errores.isEmpty()) {
            return null;
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ApiError(HttpStatus.BAD_REQUEST.value(),
                        "Parametros de paginacion invalidos", errores));
    }

    /**
     * Arma el {@link Pageable}. Al orden pedido se le agrega el id como desempate,
     * para que dos reportes con la misma fecha no salten de una pagina a otra.
     * Sin orden pedido se usa el id, que es el orden de la lista sin paginar.
     */
    static Pageable pageable(Integer pagina, Integer tamano, Sort orden) {
        Sort desempate = Sort.by(Sort.Direction.ASC, "idReporte");
        Sort sort = orden == null ? desempate : orden.and(desempate);
        return PageRequest.of(
                pagina == null ? PAGINA_POR_DEFECTO : pagina,
                tamano == null ? TAMANO_POR_DEFECTO : tamano,
                sort);
    }
}
