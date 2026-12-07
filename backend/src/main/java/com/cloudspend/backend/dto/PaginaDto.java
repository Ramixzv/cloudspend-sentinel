package com.cloudspend.backend.dto;

import java.util.List;

/** Una página de resultados. La página 0 es la primera. */
public record PaginaDto<T>(List<T> contenido, int pagina, int tamano, long totalElementos, int totalPaginas) {

    public static <T> PaginaDto<T> de(List<T> contenido, int pagina, int tamano, long totalElementos) {
        int totalPaginas = (int) Math.ceil(totalElementos / (double) tamano);
        return new PaginaDto<>(contenido, pagina, tamano, totalElementos, totalPaginas);
    }
}
