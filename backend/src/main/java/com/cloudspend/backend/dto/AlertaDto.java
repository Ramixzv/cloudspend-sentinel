package com.cloudspend.backend.dto;

import java.math.BigDecimal;

/** Alerta lista para mostrar en pantalla. */
public record AlertaDto(Long id, Integer servicioId, String servicio, Long recursoId, String recurso, String tipo, String severidad, String estado, String fechaEvento, BigDecimal valorObservado, BigDecimal valorEsperado, BigDecimal zScore, BigDecimal variacionPct, String descripcion, String detectadaEn) {
}
