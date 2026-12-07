package com.cloudspend.backend.dto;

import java.math.BigDecimal;

/** Recomendación lista para mostrar en pantalla. */
public record RecomendacionDto(Long id, Long recursoId, String recurso, String servicio, String tipo, String prioridad, String estado, String titulo, String descripcion, BigDecimal ahorroMensualEstimadoUsd, String fechaAnalisis) {
}
