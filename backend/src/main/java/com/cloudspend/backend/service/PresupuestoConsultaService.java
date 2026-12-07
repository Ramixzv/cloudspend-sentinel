package com.cloudspend.backend.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cloudspend.backend.consulta.Numeros;
import com.cloudspend.backend.consulta.Periodos;
import com.cloudspend.backend.dto.GastoDiarioServicio;
import com.cloudspend.backend.dto.PresupuestoVsGasto;
import com.cloudspend.backend.entity.Presupuesto;
import com.cloudspend.backend.entity.ServicioCloud;
import com.cloudspend.backend.exception.SolicitudInvalidaException;
import com.cloudspend.backend.repository.GastoAgregadoRepository;
import com.cloudspend.backend.repository.GastoLecturaRepository;
import com.cloudspend.backend.repository.PresupuestoLecturaRepository;
import com.cloudspend.backend.repository.ServicioCloudRepository;
import com.cloudspend.backend.security.UsuarioActual;

/** Comparación mensual entre el presupuesto asignado y el gasto real de cada servicio. */
@Service
public class PresupuestoConsultaService {

    private static final int MAX_MESES = 36;

    private final GastoAgregadoRepository gastoAgregado;
    private final GastoLecturaRepository gastoLectura;
    private final PresupuestoLecturaRepository presupuestoLectura;
    private final ServicioCloudRepository servicioRepository;

    private final UsuarioActual usuarioActual;

    public PresupuestoConsultaService(GastoAgregadoRepository gastoAgregado, GastoLecturaRepository gastoLectura,
                                      PresupuestoLecturaRepository presupuestoLectura,
                                      ServicioCloudRepository servicioRepository,
                                      UsuarioActual usuarioActual) {
        this.usuarioActual = usuarioActual;
        this.gastoAgregado = gastoAgregado;
        this.gastoLectura = gastoLectura;
        this.presupuestoLectura = presupuestoLectura;
        this.servicioRepository = servicioRepository;
    }

    /**
     * @param desdeMes "yyyy-MM"; por defecto 11 meses antes de {@code hastaMes}
     * @param hastaMes "yyyy-MM"; por defecto el mes del gasto más reciente
     */
    @Transactional(readOnly = true)
    public List<PresupuestoVsGasto> comparacion(String desdeMes, String hastaMes) {
        Long usuarioId = usuarioActual.id();
        YearMonth hasta;
        if (hastaMes == null || hastaMes.isBlank()) {
            LocalDate ultima = gastoLectura.ultimaFecha(usuarioId);
            if (ultima == null) {
                throw new SolicitudInvalidaException("Aún no hay gastos importados.");
            }
            hasta = YearMonth.from(ultima);
        } else {
            hasta = Periodos.mes(hastaMes);
        }
        YearMonth desde = desdeMes == null || desdeMes.isBlank() ? hasta.minusMonths(11) : Periodos.mes(desdeMes);
        if (desde.isAfter(hasta)) {
            throw new SolicitudInvalidaException("'desde' (" + desde + ") no puede ser posterior a 'hasta' (" + hasta + ").");
        }
        if (ChronoUnit.MONTHS.between(desde, hasta) + 1 > MAX_MESES) {
            throw new SolicitudInvalidaException("El rango no puede superar " + MAX_MESES + " meses.");
        }

        Map<String, ServicioCloud> servicios = new HashMap<>();
        for (ServicioCloud s : servicioRepository.findAll()) {
            servicios.put(String.valueOf(s.getId()), s);
        }
        Map<String, BigDecimal> presupuestos = new HashMap<>();
        for (Presupuesto p : presupuestoLectura.findByUsuarioIdAndPeriodoBetween(usuarioId, desde.atDay(1), hasta.atDay(1))) {
            presupuestos.put(clave(p.getServicio().getId(), YearMonth.from(p.getPeriodo())), p.getMontoUsd());
        }
        Map<String, BigDecimal> gastos = new HashMap<>();
        for (GastoDiarioServicio f : gastoAgregado.diarioPorServicio(usuarioId, desde.atDay(1), hasta.atEndOfMonth())) {
            gastos.merge(clave(f.servicioId(), YearMonth.from(f.fecha())), f.costoUsd(), BigDecimal::add);
        }

        // Orden: por mes y, dentro del mes, por id de servicio
        TreeSet<String> claves = new TreeSet<>();
        claves.addAll(presupuestos.keySet());
        claves.addAll(gastos.keySet());

        List<PresupuestoVsGasto> filas = new ArrayList<>();
        for (String c : claves) {
            String[] partes = c.split("\\|");
            YearMonth periodo = YearMonth.parse(partes[0]);
            Integer servicioId = Integer.valueOf(partes[1]);
            ServicioCloud servicio = servicios.get(String.valueOf(servicioId));
            if (servicio == null) {
                continue;
            }
            BigDecimal presupuesto = presupuestos.get(c);
            BigDecimal gasto = gastos.getOrDefault(c, BigDecimal.ZERO);
            boolean excedido = presupuesto != null && gasto.compareTo(presupuesto) > 0;
            filas.add(new PresupuestoVsGasto(periodo.toString(), servicioId, servicio.getCodigo(),
                    Numeros.dinero(presupuesto), Numeros.dinero(gasto),
                    presupuesto == null ? null : Numeros.dinero(gasto.subtract(presupuesto)),
                    Numeros.porcentaje(gasto, presupuesto), excedido));
        }
        return filas;
    }

    /** Clave ordenable: "2026-03|00001" (el id con ceros a la izquierda mantiene el orden numérico). */
    private static String clave(Integer servicioId, YearMonth periodo) {
        return periodo + "|" + String.format("%05d", servicioId);
    }
}
