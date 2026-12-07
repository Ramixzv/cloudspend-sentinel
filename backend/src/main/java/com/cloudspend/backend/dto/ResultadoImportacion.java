package com.cloudspend.backend.dto;

import java.util.List;

/**
 * Resultado de una importación. Las filas rechazadas no detienen el resto del archivo.
 * Las listas de errores y advertencias se recortan a las primeras 100 entradas.
 */
public record ResultadoImportacion(
        int filasLeidas,
        int filasProcesadas,
        int filasRechazadas,
        int recursosRegistrados,
        int metricasProcesadas,
        List<String> advertencias,
        List<ErrorFila> errores,
        boolean detalleTruncado) {
}
