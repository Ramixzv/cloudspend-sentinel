package com.cloudspend.backend.dto;

import java.math.BigDecimal;

/** Define el presupuesto de un servicio para un mes, o para un rango de meses si se indica hastaMes (yyyy-MM). */
public record PresupuestoEdicionSolicitud(Integer servicioId, String desdeMes, String hastaMes, BigDecimal montoUsd) {
}
