package com.cloudspend.backend.dto;

import java.math.BigDecimal;

/** Presupuesto contra gasto real de un servicio en un mes. */
public record PresupuestoVsGasto(String periodo, Integer servicioId, String servicio, BigDecimal presupuestoUsd, BigDecimal gastoUsd, BigDecimal diferenciaUsd, BigDecimal porcentajeConsumo, boolean excedido) {
}
