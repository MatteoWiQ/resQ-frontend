package com.resq.backend.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * ST-01: respuesta de un listado paginado.
 *
 * Los listados de reportes devuelven esta forma solo cuando la peticion trae
 * {@code pagina} o {@code tamano}; sin esos parametros siguen devolviendo la
 * lista completa, para no romper a los clientes que ya existen.
 *
 * @param contenido      elementos de la pagina pedida
 * @param pagina         numero de pagina, empezando en 0
 * @param tamano         cantidad maxima de elementos por pagina
 * @param totalElementos total de elementos que cumplen los filtros
 * @param totalPaginas   total de paginas con ese tamano
 * @param primera        si es la primera pagina
 * @param ultima         si es la ultima pagina
 */
public record PaginaDTO<T>(
        List<T> contenido,
        int pagina,
        int tamano,
        long totalElementos,
        int totalPaginas,
        boolean primera,
        boolean ultima) {

    public static <T> PaginaDTO<T> de(Page<T> page) {
        return new PaginaDTO<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast());
    }
}
