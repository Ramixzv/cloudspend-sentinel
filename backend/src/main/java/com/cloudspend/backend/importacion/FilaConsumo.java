package com.cloudspend.backend.importacion;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.cloudspend.backend.entity.ServicioCloud;
import com.cloudspend.backend.enums.Entorno;
import com.cloudspend.backend.enums.UnidadUso;

/** Una fila del CSV de consumo diario ya validada y convertida a sus tipos. */
public record FilaConsumo(
        int linea,
        LocalDate fecha,
        ServicioCloud servicio,
        String recursoId,
        String nombre,
        String tipoInstancia,
        String region,
        Entorno entorno,
        BigDecimal costoUsd,
        BigDecimal cantidadUso,
        UnidadUso unidadUso,
        BigDecimal cpuPct,
        BigDecimal memoriaPct) {
}
