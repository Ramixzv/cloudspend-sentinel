package com.cloudspend.backend.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cloudspend.backend.entity.GastoCloud;
import com.cloudspend.backend.entity.MetricaUtilizacion;
import com.cloudspend.backend.entity.Presupuesto;
import com.cloudspend.backend.entity.RecursoCloud;
import com.cloudspend.backend.entity.ServicioCloud;
import com.cloudspend.backend.exception.AnalisisException;
import com.cloudspend.backend.motor.MotorApi.AnalisisSolicitud;
import com.cloudspend.backend.motor.MotorApi.GastoEntrada;
import com.cloudspend.backend.motor.MotorApi.MetricaEntrada;
import com.cloudspend.backend.motor.MotorApi.PresupuestoEntrada;
import com.cloudspend.backend.motor.MotorApi.RecursoEntrada;
import com.cloudspend.backend.motor.MotorApi.ServicioEntrada;
import com.cloudspend.backend.repository.GastoLecturaRepository;
import com.cloudspend.backend.repository.MetricaLecturaRepository;
import com.cloudspend.backend.repository.PresupuestoLecturaRepository;
import com.cloudspend.backend.repository.RecursoCloudRepository;
import com.cloudspend.backend.repository.ServicioCloudRepository;
import com.cloudspend.backend.security.UsuarioActual;

/**
 * Lee la base de datos y arma la petición para el motor analítico. Solo lectura, sin llamadas HTTP.
 * Solo incluye datos del usuario con sesión: el motor nunca recibe información de otras cuentas.
 */
@Service
public class AnalisisDatosService {

    private final ServicioCloudRepository servicioRepository;
    private final RecursoCloudRepository recursoRepository;
    private final GastoLecturaRepository gastoLectura;
    private final MetricaLecturaRepository metricaLectura;
    private final PresupuestoLecturaRepository presupuestoLectura;
    private final UsuarioActual usuarioActual;
    private final int diasHistorial;

    public AnalisisDatosService(ServicioCloudRepository servicioRepository,
                                RecursoCloudRepository recursoRepository,
                                GastoLecturaRepository gastoLectura,
                                MetricaLecturaRepository metricaLectura,
                                PresupuestoLecturaRepository presupuestoLectura,
                                UsuarioActual usuarioActual,
                                @Value("${motor.dias-historial:400}") int diasHistorial) {
        this.servicioRepository = servicioRepository;
        this.recursoRepository = recursoRepository;
        this.gastoLectura = gastoLectura;
        this.metricaLectura = metricaLectura;
        this.presupuestoLectura = presupuestoLectura;
        this.usuarioActual = usuarioActual;
        this.diasHistorial = diasHistorial;
    }

    /**
     * @param fechaCorte último día a analizar; si es null se usa la fecha del gasto más reciente del usuario
     * @param desde      primer día a analizar (opcional; por defecto el motor espera a tener historial suficiente)
     * @param umbrales   umbrales a sobrescribir (opcional)
     */
    @Transactional(readOnly = true)
    public AnalisisSolicitud construirSolicitud(LocalDate fechaCorte, LocalDate desde, Map<String, Double> umbrales) {
        Long usuarioId = usuarioActual.id();
        LocalDate corte = fechaCorte != null ? fechaCorte : gastoLectura.ultimaFecha(usuarioId);
        if (corte == null) {
            throw new AnalisisException("No hay gastos importados. Importa primero el CSV de consumo diario.");
        }
        if (desde != null && desde.isAfter(corte)) {
            throw new AnalisisException("'desde' (" + desde + ") no puede ser posterior a 'fechaCorte' (" + corte + ").");
        }
        LocalDate inicio = corte.minusDays(diasHistorial);

        List<ServicioEntrada> servicios = servicioRepository.findAll().stream()
                .map(this::aServicio).toList();
        List<RecursoEntrada> recursos = recursoRepository.findByUsuarioId(usuarioId).stream()
                .map(this::aRecurso).toList();
        List<GastoEntrada> gastos = gastoLectura.findByRecurso_UsuarioIdAndFechaBetween(usuarioId, inicio, corte).stream()
                .map(this::aGasto).toList();
        if (gastos.isEmpty()) {
            throw new AnalisisException("No hay gastos entre " + inicio + " y " + corte + ".");
        }
        List<PresupuestoEntrada> presupuestos = presupuestoLectura.findByUsuarioId(usuarioId).stream()
                .map(this::aPresupuesto).toList();
        List<MetricaEntrada> metricas = metricaLectura.findByRecurso_UsuarioIdAndFechaBetween(usuarioId, inicio, corte).stream()
                .map(this::aMetrica).toList();

        return new AnalisisSolicitud(corte.toString(), desde == null ? null : desde.toString(),
                umbrales, servicios, recursos, gastos, presupuestos, metricas);
    }

    private ServicioEntrada aServicio(ServicioCloud s) {
        return new ServicioEntrada(s.getId(), s.getCodigo(), s.getCategoria().name(), s.isMideUtilizacion());
    }

    private RecursoEntrada aRecurso(RecursoCloud r) {
        return new RecursoEntrada(r.getId(), r.getServicio().getId(), r.getIdentificador(), r.getNombre(),
                r.getTipoInstancia(), r.getEntorno().name());
    }

    private GastoEntrada aGasto(GastoCloud g) {
        return new GastoEntrada(g.getRecurso().getId(), g.getFecha().toString(), g.getCostoUsd(),
                g.getCantidadUso(), g.getUnidadUso() == null ? null : g.getUnidadUso().name());
    }

    private PresupuestoEntrada aPresupuesto(Presupuesto p) {
        return new PresupuestoEntrada(p.getServicio().getId(), p.getPeriodo().toString(), p.getMontoUsd());
    }

    private MetricaEntrada aMetrica(MetricaUtilizacion m) {
        return new MetricaEntrada(m.getRecurso().getId(), m.getFecha().toString(), m.getCpuPromedioPct(),
                m.getMemoriaPromedioPct());
    }
}
