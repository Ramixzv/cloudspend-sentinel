package com.cloudspend.backend.importacion;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

import com.cloudspend.backend.dto.ErrorFila;
import com.cloudspend.backend.entity.ServicioCloud;
import com.cloudspend.backend.importacion.LectorCsv.FilaCsv;

/** Valida el CSV de presupuestos mensuales: columnas servicio, periodo (yyyy-MM-01 o yyyy-MM) y monto_usd. */
public final class PresupuestoCsvProcesador {

    private static final List<String> OBLIGATORIAS = List.of("servicio", "periodo", "monto_usd");
    private static final BigDecimal MAX_MONTO = new BigDecimal("9999999999.99");   // NUMERIC(12,2)

    private PresupuestoCsvProcesador() {
    }

    public static ParseoPresupuestos procesar(List<FilaCsv> filas, Function<String, ServicioCloud> buscarServicio) {
        List<String> encabezado = CsvUtil.leerEncabezado(filas, OBLIGATORIAS);
        List<FilaPresupuesto> validas = new ArrayList<>();
        List<ErrorFila> errores = new ArrayList<>();

        for (int i = 1; i < filas.size(); i++) {
            FilaCsv fila = filas.get(i);
            int linea = fila.linea();
            if (fila.campos().size() != encabezado.size()) {
                errores.add(new ErrorFila(linea, "Se esperaban " + encabezado.size()
                        + " columnas y hay " + fila.campos().size() + "."));
                continue;
            }
            Map<String, String> v = CsvUtil.aMapa(encabezado, fila.campos());
            List<String> problemas = new ArrayList<>();

            ServicioCloud servicio = buscarServicio.apply(v.get("servicio").toUpperCase(Locale.ROOT));
            if (servicio == null) {
                problemas.add("servicio desconocido: '" + v.get("servicio") + "'");
            }

            LocalDate periodo = null;
            String periodoTexto = v.get("periodo");
            try {
                if (periodoTexto.length() == 7) {
                    periodo = YearMonth.parse(periodoTexto).atDay(1);
                } else {
                    periodo = LocalDate.parse(periodoTexto);
                    if (periodo.getDayOfMonth() != 1) {
                        problemas.add("periodo debe ser el día 1 del mes: '" + periodoTexto + "'");
                    }
                }
            } catch (DateTimeParseException e) {
                problemas.add("periodo inválido (use yyyy-MM-01 o yyyy-MM): '" + periodoTexto + "'");
            }

            BigDecimal monto = null;
            if (v.get("monto_usd").isEmpty()) {
                problemas.add("monto_usd es obligatorio");
            } else {
                monto = CsvUtil.decimal(v.get("monto_usd"), "monto_usd", 2, MAX_MONTO, problemas);
                if (monto != null && monto.signum() == 0) {
                    problemas.add("monto_usd debe ser mayor que cero");
                }
            }

            if (!problemas.isEmpty()) {
                errores.add(new ErrorFila(linea, String.join("; ", problemas)));
                continue;
            }
            validas.add(new FilaPresupuesto(linea, servicio, periodo, monto));
        }
        return new ParseoPresupuestos(filas.size() - 1, validas, errores);
    }
}
