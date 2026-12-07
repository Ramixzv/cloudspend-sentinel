package com.cloudspend.backend.dto;

import java.math.BigDecimal;

/** Gasto de un servicio en el mes del resumen. */
public record ServicioResumen(Integer servicioId, String codigo, String nombre, BigDecimal gastoUsd, BigDecimal presupuestoUsd, BigDecimal porcentajeConsumo, BigDecimal porcentajeDelTotal) {
}
