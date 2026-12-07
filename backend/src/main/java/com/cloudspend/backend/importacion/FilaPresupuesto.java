package com.cloudspend.backend.importacion;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.cloudspend.backend.entity.ServicioCloud;

/** Una fila del CSV de presupuestos ya validada. El periodo es siempre el día 1 del mes. */
public record FilaPresupuesto(int linea, ServicioCloud servicio, LocalDate periodo, BigDecimal montoUsd) {
}
