package com.cloudspend.backend.dto;

import java.math.BigDecimal;
import java.util.List;

/** Tarjetas y distribución del dashboard para un mes. */
public record ResumenDashboard(String mes, int diasConDatos, int diasDelMes, BigDecimal gastoTotalUsd, BigDecimal presupuestoTotalUsd, BigDecimal porcentajeConsumo, BigDecimal gastoMesAnteriorUsd, BigDecimal variacionGastoDiarioPct, BigDecimal proyeccionFinMesUsd, long alertasNuevas, long recomendacionesPendientes, BigDecimal ahorroPotencialMensualUsd, List<ServicioResumen> porServicio) {
}
