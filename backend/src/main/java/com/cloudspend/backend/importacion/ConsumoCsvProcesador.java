package com.cloudspend.backend.importacion;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import com.cloudspend.backend.dto.ErrorFila;
import com.cloudspend.backend.entity.ServicioCloud;
import com.cloudspend.backend.enums.Entorno;
import com.cloudspend.backend.enums.UnidadUso;
import com.cloudspend.backend.importacion.LectorCsv.FilaCsv;

/**
 * Valida el CSV de consumo diario. No toca la base de datos: recibe una función para buscar servicios,
 * lo que permite probarlo de forma aislada.
 */
public final class ConsumoCsvProcesador {

    private static final List<String> OBLIGATORIAS = List.of(
            "fecha", "servicio", "recurso_id", "nombre_recurso", "region", "entorno", "costo_usd");

    private static final BigDecimal MAX_COSTO = new BigDecimal("9999999999.99");        // NUMERIC(12,2)
    private static final BigDecimal MAX_CANTIDAD = new BigDecimal("99999999999.999");    // NUMERIC(14,3)
    private static final BigDecimal MAX_PORCENTAJE = new BigDecimal("100");        // 0 a 100

    private ConsumoCsvProcesador() {
    }

    public static ParseoConsumo procesar(List<FilaCsv> filas, Function<String, ServicioCloud> buscarServicio) {
        List<String> encabezado = CsvUtil.leerEncabezado(filas, OBLIGATORIAS);
        List<FilaConsumo> validas = new ArrayList<>();
        List<ErrorFila> errores = new ArrayList<>();
        List<String> advertencias = new ArrayList<>();
        Set<String> vistos = new HashSet<>();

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

            LocalDate fecha = null;
            try {
                fecha = LocalDate.parse(v.get("fecha"));
            } catch (DateTimeParseException e) {
                problemas.add("fecha inválida (use yyyy-MM-dd): '" + v.get("fecha") + "'");
            }

            ServicioCloud servicio = buscarServicio.apply(v.get("servicio").toUpperCase(Locale.ROOT));
            if (servicio == null) {
                problemas.add("servicio desconocido: '" + v.get("servicio") + "'");
            }

            String recursoId = v.get("recurso_id");
            if (recursoId.isEmpty() || recursoId.length() > 100) {
                problemas.add("recurso_id vacío o de más de 100 caracteres");
            }
            String nombre = v.get("nombre_recurso");
            if (nombre.isEmpty() || nombre.length() > 100) {
                problemas.add("nombre_recurso vacío o de más de 100 caracteres");
            }
            String tipoInstancia = CsvUtil.opcional(v, "tipo_instancia");
            if (tipoInstancia != null && tipoInstancia.length() > 50) {
                problemas.add("tipo_instancia de más de 50 caracteres");
            }
            String region = v.get("region");
            if (region.isEmpty() || region.length() > 30) {
                problemas.add("region vacía o de más de 30 caracteres");
            }

            Entorno entorno = null;
            try {
                entorno = Entorno.valueOf(v.get("entorno").toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                problemas.add("entorno inválido (use PROD, DEV o TEST): '" + v.get("entorno") + "'");
            }

            BigDecimal costo = null;
            if (v.get("costo_usd").isEmpty()) {
                problemas.add("costo_usd es obligatorio");
            } else {
                costo = CsvUtil.decimal(v.get("costo_usd"), "costo_usd", 2, MAX_COSTO, problemas);
            }

            BigDecimal cantidad = null;
            String cantidadTexto = CsvUtil.opcional(v, "cantidad_uso");
            if (cantidadTexto != null) {
                cantidad = CsvUtil.decimal(cantidadTexto, "cantidad_uso", 3, MAX_CANTIDAD, problemas);
            }

            UnidadUso unidad = null;
            String unidadTexto = CsvUtil.opcional(v, "unidad_uso");
            if (unidadTexto != null) {
                try {
                    unidad = UnidadUso.valueOf(unidadTexto.toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException e) {
                    problemas.add("unidad_uso inválida (use HORAS o GB): '" + unidadTexto + "'");
                }
            }

            BigDecimal cpu = null;
            BigDecimal memoria = null;
            String cpuTexto = CsvUtil.opcional(v, "cpu_promedio_pct");
            String memoriaTexto = CsvUtil.opcional(v, "memoria_promedio_pct");
            if (cpuTexto != null || memoriaTexto != null) {
                if (cpuTexto == null || memoriaTexto == null) {
                    problemas.add("cpu_promedio_pct y memoria_promedio_pct deben venir juntas");
                } else {
                    cpu = CsvUtil.decimal(cpuTexto, "cpu_promedio_pct", 2, MAX_PORCENTAJE, problemas);
                    memoria = CsvUtil.decimal(memoriaTexto, "memoria_promedio_pct", 2, MAX_PORCENTAJE, problemas);
                }
            }
            if (servicio != null && !servicio.isMideUtilizacion() && (cpu != null || memoria != null)) {
                advertencias.add("Línea " + linea + ": " + servicio.getCodigo()
                        + " no mide utilización; se ignoran cpu y memoria.");
                cpu = null;
                memoria = null;
            }

            if (!problemas.isEmpty()) {
                errores.add(new ErrorFila(linea, String.join("; ", problemas)));
                continue;
            }
            if (!vistos.add(servicio.getCodigo() + "|" + recursoId + "|" + fecha)) {
                advertencias.add("Línea " + linea + ": el par (recurso, fecha) está repetido en el archivo;"
                        + " prevalece esta fila.");
            }
            validas.add(new FilaConsumo(linea, fecha, servicio, recursoId, nombre, tipoInstancia, region,
                    entorno, costo, cantidad, unidad, cpu, memoria));
        }
        return new ParseoConsumo(filas.size() - 1, validas, errores, advertencias);
    }
}
