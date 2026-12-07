package com.cloudspend.backend.dto;

import java.math.BigDecimal;

/** Gasto total de un recurso en un rango de fechas (resultado de la consulta agregada). */
public record GastoPorRecurso(Long recursoId, BigDecimal costoUsd) {
}
