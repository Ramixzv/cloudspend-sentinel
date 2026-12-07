package com.cloudspend.backend.dto;

import java.math.BigDecimal;

/** Recurso con su gasto en el mes (ranking de mayor impacto económico). */
public record RecursoGasto(Long recursoId, String nombre, String servicio, String entorno, String tipoInstancia, BigDecimal gastoUsd, BigDecimal porcentajeDelTotal) {
}
