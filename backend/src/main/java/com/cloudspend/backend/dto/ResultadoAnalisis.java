package com.cloudspend.backend.dto;

import java.util.Map;

/** Resumen de un análisis ejecutado y guardado. */
public record ResultadoAnalisis(
        String fechaCorte,
        String desde,
        int filasAnalizadas,
        int alertasGuardadas,
        int recomendacionesGuardadas,
        Map<String, Long> alertasPorSeveridad,
        Map<String, Long> alertasPorTipo) {
}
