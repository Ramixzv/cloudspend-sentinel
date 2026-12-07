package com.cloudspend.backend.motor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Contrato JSON con el motor analítico (FastAPI). Los nombres de los campos coinciden con los de
 * motor-analitico/app/modelos.py (camelCase). Las fechas viajan como texto ISO (yyyy-MM-dd).
 */
public final class MotorApi {

    private MotorApi() {
    }

    // ------------------------------------------------------------ petición
    public record AnalisisSolicitud(String fechaCorte, String desde, Map<String, Double> umbrales,
                                    List<ServicioEntrada> servicios, List<RecursoEntrada> recursos,
                                    List<GastoEntrada> gastos, List<PresupuestoEntrada> presupuestos,
                                    List<MetricaEntrada> metricas) {
    }

    public record ServicioEntrada(Integer id, String codigo, String categoria, boolean mideUtilizacion) {
    }

    public record RecursoEntrada(Long id, Integer servicioId, String identificador, String nombre,
                                 String tipoInstancia, String entorno) {
    }

    public record GastoEntrada(Long recursoId, String fecha, BigDecimal costoUsd, BigDecimal cantidadUso,
                               String unidadUso) {
    }

    public record PresupuestoEntrada(Integer servicioId, String periodo, BigDecimal montoUsd) {
    }

    public record MetricaEntrada(Long recursoId, String fecha, BigDecimal cpuPromedioPct,
                                 BigDecimal memoriaPromedioPct) {
    }

    // ------------------------------------------------------------ respuesta
    public record AnalisisRespuesta(ResumenMotor resumen, List<AlertaMotor> alertas,
                                    List<RecomendacionMotor> recomendaciones) {
    }

    public record ResumenMotor(String fechaCorte, String desde, int filasGastos, int totalAlertas,
                               int totalRecomendaciones) {
    }

    public record AlertaMotor(Integer servicioId, Long recursoId, String tipo, String severidad,
                              String fechaEvento, BigDecimal valorObservado, BigDecimal valorEsperado,
                              BigDecimal zScore, BigDecimal variacionPct, String descripcion) {
    }

    public record RecomendacionMotor(Long recursoId, String tipo, String prioridad, String titulo,
                                     String descripcion, BigDecimal ahorroMensualEstimadoUsd,
                                     String fechaAnalisis) {
    }
}
