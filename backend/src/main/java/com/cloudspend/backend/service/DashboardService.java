package com.cloudspend.backend.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cloudspend.backend.consulta.Numeros;
import com.cloudspend.backend.consulta.Periodos;
import com.cloudspend.backend.dto.Evolucion;
import com.cloudspend.backend.dto.GastoDiarioServicio;
import com.cloudspend.backend.dto.GastoPorRecurso;
import com.cloudspend.backend.dto.RecursoGasto;
import com.cloudspend.backend.dto.ResumenDashboard;
import com.cloudspend.backend.dto.SerieServicio;
import com.cloudspend.backend.dto.ServicioResumen;
import com.cloudspend.backend.entity.Presupuesto;
import com.cloudspend.backend.entity.Recomendacion;
import com.cloudspend.backend.entity.RecursoCloud;
import com.cloudspend.backend.entity.ServicioCloud;
import com.cloudspend.backend.enums.EstadoAlerta;
import com.cloudspend.backend.enums.EstadoRecomendacion;
import com.cloudspend.backend.exception.SolicitudInvalidaException;
import com.cloudspend.backend.repository.AlertaLecturaRepository;
import com.cloudspend.backend.repository.GastoAgregadoRepository;
import com.cloudspend.backend.repository.GastoLecturaRepository;
import com.cloudspend.backend.repository.PresupuestoLecturaRepository;
import com.cloudspend.backend.repository.RecomendacionLecturaRepository;
import com.cloudspend.backend.repository.RecursoCloudRepository;
import com.cloudspend.backend.repository.ServicioCloudRepository;
import com.cloudspend.backend.security.UsuarioActual;

/** Datos del dashboard: resumen mensual, evolución del gasto y ranking de recursos. */
@Service
public class DashboardService {

    private static final int MAX_DIAS_EVOLUCION = 400;
    private static final int MAX_LIMITE_RANKING = 50;

    private final GastoAgregadoRepository gastoAgregado;
    private final GastoLecturaRepository gastoLectura;
    private final PresupuestoLecturaRepository presupuestoLectura;
    private final ServicioCloudRepository servicioRepository;
    private final RecursoCloudRepository recursoRepository;
    private final AlertaLecturaRepository alertaLectura;
    private final RecomendacionLecturaRepository recomendacionLectura;

    private final UsuarioActual usuarioActual;

    public DashboardService(GastoAgregadoRepository gastoAgregado,
                            GastoLecturaRepository gastoLectura,
                            PresupuestoLecturaRepository presupuestoLectura,
                            ServicioCloudRepository servicioRepository,
                            RecursoCloudRepository recursoRepository,
                            AlertaLecturaRepository alertaLectura,
                            RecomendacionLecturaRepository recomendacionLectura,
                            UsuarioActual usuarioActual) {
        this.usuarioActual = usuarioActual;
        this.gastoAgregado = gastoAgregado;
        this.gastoLectura = gastoLectura;
        this.presupuestoLectura = presupuestoLectura;
        this.servicioRepository = servicioRepository;
        this.recursoRepository = recursoRepository;
        this.alertaLectura = alertaLectura;
        this.recomendacionLectura = recomendacionLectura;
    }

    // ------------------------------------------------------------------ resumen
    /** @param mesTexto "yyyy-MM"; si es null se usa el mes del gasto más reciente */
    @Transactional(readOnly = true)
    public ResumenDashboard resumen(String mesTexto) {
        Long usuarioId = usuarioActual.id();
        LocalDate ultima = ultimaFecha(usuarioId);
        YearMonth mes = mesTexto == null || mesTexto.isBlank() ? YearMonth.from(ultima) : Periodos.mes(mesTexto);
        YearMonth anterior = mes.minusMonths(1);

        Map<Integer, BigDecimal> gastoPorServicio = new HashMap<>();
        Set<LocalDate> diasMes = new HashSet<>();
        Set<LocalDate> diasAnterior = new HashSet<>();
        BigDecimal totalMes = BigDecimal.ZERO;
        BigDecimal totalAnterior = BigDecimal.ZERO;
        for (GastoDiarioServicio f : gastoAgregado.diarioPorServicio(usuarioId, anterior.atDay(1), mes.atEndOfMonth())) {
            if (YearMonth.from(f.fecha()).equals(mes)) {
                gastoPorServicio.merge(f.servicioId(), f.costoUsd(), BigDecimal::add);
                totalMes = totalMes.add(f.costoUsd());
                diasMes.add(f.fecha());
            } else {
                totalAnterior = totalAnterior.add(f.costoUsd());
                diasAnterior.add(f.fecha());
            }
        }
        if (diasMes.isEmpty()) {
            throw new SolicitudInvalidaException("No hay gastos registrados en " + mes + ".");
        }

        // Presupuestos del mes
        Map<Integer, BigDecimal> presupuestoPorServicio = new HashMap<>();
        BigDecimal presupuestoTotal = null;
        for (Presupuesto p : presupuestoLectura.findByUsuarioIdAndPeriodoBetween(usuarioId, mes.atDay(1), mes.atDay(1))) {
            presupuestoPorServicio.put(p.getServicio().getId(), p.getMontoUsd());
            presupuestoTotal = presupuestoTotal == null ? p.getMontoUsd() : presupuestoTotal.add(p.getMontoUsd());
        }

        // Comparación con el mes anterior: promedio diario, para que no distorsionen los meses incompletos
        BigDecimal promedioMes = Numeros.promedio(totalMes, diasMes.size());
        BigDecimal promedioAnterior = diasAnterior.isEmpty() ? null : Numeros.promedio(totalAnterior, diasAnterior.size());
        BigDecimal proyeccion = diasMes.size() < mes.lengthOfMonth()
                ? promedioMes.multiply(BigDecimal.valueOf(mes.lengthOfMonth()))
                : totalMes;

        List<ServicioResumen> porServicio = new ArrayList<>();
        List<ServicioCloud> servicios = new ArrayList<>(servicioRepository.findAll());
        servicios.sort(Comparator.comparing(ServicioCloud::getId));
        for (ServicioCloud s : servicios) {
            BigDecimal gasto = gastoPorServicio.getOrDefault(s.getId(), BigDecimal.ZERO);
            BigDecimal presupuesto = presupuestoPorServicio.get(s.getId());
            porServicio.add(new ServicioResumen(s.getId(), s.getCodigo(), s.getNombre(), Numeros.dinero(gasto),
                    Numeros.dinero(presupuesto), Numeros.porcentaje(gasto, presupuesto),
                    Numeros.porcentaje(gasto, totalMes)));
        }

        BigDecimal ahorro = BigDecimal.ZERO;
        List<Recomendacion> pendientes = recomendacionLectura.findByRecurso_UsuarioIdAndEstado(usuarioId, EstadoRecomendacion.PENDIENTE);
        for (Recomendacion r : pendientes) {
            ahorro = ahorro.add(r.getAhorroMensualEstimadoUsd());
        }

        return new ResumenDashboard(mes.toString(), diasMes.size(), mes.lengthOfMonth(),
                Numeros.dinero(totalMes), Numeros.dinero(presupuestoTotal),
                Numeros.porcentaje(totalMes, presupuestoTotal),
                diasAnterior.isEmpty() ? null : Numeros.dinero(totalAnterior),
                Numeros.variacionPct(promedioMes, promedioAnterior),
                Numeros.dinero(proyeccion),
                alertaLectura.countByUsuarioIdAndEstado(usuarioId, EstadoAlerta.NUEVA), pendientes.size(), Numeros.dinero(ahorro),
                porServicio);
    }

    // ------------------------------------------------------------------ evolución
    /**
     * @param agrupacion "MES" (por defecto) o "DIA"
     * @param desde      primer día; por defecto 12 meses (MES) o 30 días (DIA) antes de {@code hasta}
     * @param hasta      último día; por defecto el gasto más reciente
     */
    @Transactional(readOnly = true)
    public Evolucion evolucion(String agrupacion, LocalDate desde, LocalDate hasta) {
        Long usuarioId = usuarioActual.id();
        boolean porMes = agrupacion == null || agrupacion.isBlank() || agrupacion.trim().equalsIgnoreCase("MES");
        if (!porMes && !agrupacion.trim().toUpperCase(Locale.ROOT).equals("DIA")) {
            throw new SolicitudInvalidaException("Agrupación inválida '" + agrupacion + "'. Usa MES o DIA.");
        }
        LocalDate fin = hasta != null ? hasta : ultimaFecha(usuarioId);
        LocalDate inicio;
        if (porMes) {
            inicio = desde != null ? desde.withDayOfMonth(1) : YearMonth.from(fin).minusMonths(11).atDay(1);
        } else {
            inicio = desde != null ? desde : fin.minusDays(29);
        }
        if (inicio.isAfter(fin)) {
            throw new SolicitudInvalidaException("'desde' (" + inicio + ") no puede ser posterior a 'hasta' (" + fin + ").");
        }
        if (ChronoUnit.DAYS.between(inicio, fin) + 1 > MAX_DIAS_EVOLUCION && !porMes) {
            throw new SolicitudInvalidaException("El rango diario no puede superar " + MAX_DIAS_EVOLUCION + " días.");
        }

        // Eje X continuo: se incluyen también los periodos sin gasto (con valor 0)
        List<String> etiquetas = new ArrayList<>();
        if (porMes) {
            for (YearMonth m = YearMonth.from(inicio); !m.isAfter(YearMonth.from(fin)); m = m.plusMonths(1)) {
                etiquetas.add(m.toString());
            }
        } else {
            for (LocalDate d = inicio; !d.isAfter(fin); d = d.plusDays(1)) {
                etiquetas.add(d.toString());
            }
        }
        Map<String, Integer> posicion = new HashMap<>();
        for (int i = 0; i < etiquetas.size(); i++) {
            posicion.put(etiquetas.get(i), i);
        }

        List<ServicioCloud> servicios = new ArrayList<>(servicioRepository.findAll());
        servicios.sort(Comparator.comparing(ServicioCloud::getId));
        Map<Integer, BigDecimal[]> valores = new HashMap<>();
        for (ServicioCloud s : servicios) {
            BigDecimal[] fila = new BigDecimal[etiquetas.size()];
            java.util.Arrays.fill(fila, BigDecimal.ZERO);
            valores.put(s.getId(), fila);
        }
        BigDecimal[] total = new BigDecimal[etiquetas.size()];
        java.util.Arrays.fill(total, BigDecimal.ZERO);

        LocalDate consultaHasta = porMes ? YearMonth.from(fin).atEndOfMonth() : fin;
        for (GastoDiarioServicio f : gastoAgregado.diarioPorServicio(usuarioId, inicio, consultaHasta)) {
            String clave = porMes ? YearMonth.from(f.fecha()).toString() : f.fecha().toString();
            Integer i = posicion.get(clave);
            BigDecimal[] fila = valores.get(f.servicioId());
            if (i == null || fila == null) {
                continue;
            }
            fila[i] = fila[i].add(f.costoUsd());
            total[i] = total[i].add(f.costoUsd());
        }

        List<SerieServicio> series = new ArrayList<>();
        for (ServicioCloud s : servicios) {
            series.add(new SerieServicio(s.getId(), s.getCodigo(), redondear(valores.get(s.getId()))));
        }
        return new Evolucion(porMes ? "MES" : "DIA", inicio.toString(), fin.toString(), etiquetas,
                redondear(total), series);
    }

    private static List<BigDecimal> redondear(BigDecimal[] valores) {
        List<BigDecimal> lista = new ArrayList<>();
        for (BigDecimal v : valores) {
            lista.add(Numeros.dinero(v));
        }
        return lista;
    }

    // ------------------------------------------------------------------ ranking de recursos
    /** Los recursos que más gastaron en el mes (por defecto el mes del gasto más reciente). */
    @Transactional(readOnly = true)
    public List<RecursoGasto> topRecursos(String mesTexto, Integer limite) {
        Long usuarioId = usuarioActual.id();
        int tope = limite == null ? 5 : limite;
        if (tope < 1 || tope > MAX_LIMITE_RANKING) {
            throw new SolicitudInvalidaException("'limite' debe estar entre 1 y " + MAX_LIMITE_RANKING + ".");
        }
        YearMonth mes = mesTexto == null || mesTexto.isBlank() ? YearMonth.from(ultimaFecha(usuarioId)) : Periodos.mes(mesTexto);

        List<GastoPorRecurso> totales = gastoAgregado.totalPorRecurso(usuarioId, mes.atDay(1), mes.atEndOfMonth());
        BigDecimal granTotal = BigDecimal.ZERO;
        for (GastoPorRecurso t : totales) {
            granTotal = granTotal.add(t.costoUsd());
        }
        Map<Long, RecursoCloud> recursos = new HashMap<>();
        for (RecursoCloud r : recursoRepository.findByUsuarioId(usuarioId)) {
            recursos.put(r.getId(), r);
        }

        List<RecursoGasto> ranking = new ArrayList<>();
        for (GastoPorRecurso t : totales) {
            RecursoCloud r = recursos.get(t.recursoId());
            if (r == null) {
                continue;
            }
            ranking.add(new RecursoGasto(r.getId(), r.getNombre(), r.getServicio().getCodigo(),
                    r.getEntorno().name(), r.getTipoInstancia(), Numeros.dinero(t.costoUsd()),
                    Numeros.porcentaje(t.costoUsd(), granTotal)));
        }
        ranking.sort(Comparator.comparing(RecursoGasto::gastoUsd).reversed());
        return ranking.size() > tope ? ranking.subList(0, tope) : ranking;
    }

    private LocalDate ultimaFecha(Long usuarioId) {
        LocalDate ultima = gastoLectura.ultimaFecha(usuarioId);
        if (ultima == null) {
            throw new SolicitudInvalidaException("Aún no hay gastos importados.");
        }
        return ultima;
    }
}
