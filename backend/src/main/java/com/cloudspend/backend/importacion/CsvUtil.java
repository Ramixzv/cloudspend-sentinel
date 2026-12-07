package com.cloudspend.backend.importacion;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.cloudspend.backend.exception.ImportacionException;
import com.cloudspend.backend.importacion.LectorCsv.FilaCsv;

/** Utilidades compartidas por los procesadores de CSV. */
final class CsvUtil {

    private CsvUtil() {
    }

    /** Devuelve el encabezado normalizado (minúsculas, sin espacios) y exige las columnas obligatorias. */
    static List<String> leerEncabezado(List<FilaCsv> filas, List<String> obligatorias) {
        if (filas.isEmpty()) {
            throw new ImportacionException("El archivo está vacío.");
        }
        List<String> encabezado = filas.get(0).campos().stream()
                .map(s -> s.trim().toLowerCase(Locale.ROOT))
                .toList();
        List<String> faltan = obligatorias.stream().filter(c -> !encabezado.contains(c)).toList();
        if (!faltan.isEmpty()) {
            throw new ImportacionException("Faltan columnas obligatorias en el encabezado: "
                    + String.join(", ", faltan) + ".");
        }
        return encabezado;
    }

    static Map<String, String> aMapa(List<String> encabezado, List<String> campos) {
        Map<String, String> mapa = new LinkedHashMap<>();
        for (int i = 0; i < encabezado.size(); i++) {
            mapa.put(encabezado.get(i), campos.get(i).trim());
        }
        return mapa;
    }

    /** Valor de una columna opcional: null si la columna no existe o viene vacía. */
    static String opcional(Map<String, String> fila, String columna) {
        String valor = fila.get(columna);
        return valor == null || valor.isEmpty() ? null : valor;
    }

    /**
     * Convierte a decimal con la escala indicada. Agrega un problema (y devuelve null) si no es un número,
     * es negativo o es mayor o igual que {@code maximoExclusivo}.
     */
    static BigDecimal decimal(String texto, String columna, int escala, BigDecimal maximo, List<String> problemas) {
    try {
        BigDecimal original = new BigDecimal(texto);
        if (original.signum() < 0) {
            problemas.add(columna + " no puede ser negativo: '" + texto + "'");
            return null;
        }
        if (original.compareTo(maximo) > 0) {
            problemas.add(columna + " fuera de rango (máximo " + maximo.toPlainString() + "): '" + texto + "'");
            return null;
        }
        return original.setScale(escala, RoundingMode.HALF_UP);
    } catch (NumberFormatException e) {
        problemas.add(columna + " no es un número válido: '" + texto + "'");
        return null;
    }
}
}
