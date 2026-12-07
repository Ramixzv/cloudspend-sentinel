package com.cloudspend.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Gasto de un servicio en un día (resultado de la consulta agregada). */
public record GastoDiarioServicio(Integer servicioId, LocalDate fecha, BigDecimal costoUsd) {
}
