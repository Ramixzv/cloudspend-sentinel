package com.cloudspend.backend.consulta;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;

import com.cloudspend.backend.exception.SolicitudInvalidaException;

public final class Periodos {

    private Periodos() {
    }

    /** Convierte "2026-10" en un mes; lanza SolicitudInvalidaException si el formato no es válido. */
    public static YearMonth mes(String texto) {
        try {
            return YearMonth.parse(texto.trim());
        } catch (DateTimeParseException | NullPointerException e) {
            throw new SolicitudInvalidaException("Mes inválido '" + texto + "'. Usa el formato yyyy-MM, por ejemplo 2026-10.");
        }
    }
}
