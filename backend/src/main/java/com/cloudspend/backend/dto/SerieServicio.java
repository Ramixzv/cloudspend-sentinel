package com.cloudspend.backend.dto;

import java.math.BigDecimal;
import java.util.List;

/** Serie de valores (una por etiqueta) de un servicio, lista para Chart.js. */
public record SerieServicio(Integer servicioId, String codigo, List<BigDecimal> valores) {
}
