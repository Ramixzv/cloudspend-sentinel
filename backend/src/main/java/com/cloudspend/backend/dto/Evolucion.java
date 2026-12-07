package com.cloudspend.backend.dto;

import java.math.BigDecimal;
import java.util.List;

/** Evolución del gasto: etiquetas del eje X, total y una serie por servicio. */
public record Evolucion(String agrupacion, String desde, String hasta, List<String> etiquetas, List<BigDecimal> total, List<SerieServicio> series) {
}
