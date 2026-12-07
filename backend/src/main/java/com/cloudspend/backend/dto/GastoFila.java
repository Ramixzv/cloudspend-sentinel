package com.cloudspend.backend.dto;

import java.math.BigDecimal;

/** Una fila del histórico de gastos (un recurso en un día). */
public record GastoFila(Long id, String fecha, Integer servicioId, String servicio, Long recursoId, String recurso, String entorno, BigDecimal costoUsd, BigDecimal cantidadUso, String unidadUso) {
}
