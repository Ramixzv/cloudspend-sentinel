package com.cloudspend.backend.consulta;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Operaciones con dinero y porcentajes; devuelven null cuando el cálculo no tiene sentido (sin dividir entre cero). */
public final class Numeros {

    private static final BigDecimal CIEN = BigDecimal.valueOf(100);

    private Numeros() {
    }

    public static BigDecimal dinero(BigDecimal valor) {
        return valor == null ? null : valor.setScale(2, RoundingMode.HALF_UP);
    }

    /** parte / total * 100, con 2 decimales; null si no hay total. */
    public static BigDecimal porcentaje(BigDecimal parte, BigDecimal total) {
        if (parte == null || total == null || total.signum() == 0) {
            return null;
        }
        return parte.multiply(CIEN).divide(total, 2, RoundingMode.HALF_UP);
    }

    /** (actual / base - 1) * 100, con 2 decimales; null si la base no es positiva. */
    public static BigDecimal variacionPct(BigDecimal actual, BigDecimal base) {
        if (actual == null || base == null || base.signum() <= 0) {
            return null;
        }
        return actual.subtract(base).multiply(CIEN).divide(base, 2, RoundingMode.HALF_UP);
    }

    public static BigDecimal promedio(BigDecimal total, int cantidad) {
        return total.divide(BigDecimal.valueOf(cantidad), 6, RoundingMode.HALF_UP);
    }
}
