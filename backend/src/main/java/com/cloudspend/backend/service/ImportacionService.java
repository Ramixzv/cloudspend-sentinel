package com.cloudspend.backend.service;

import com.cloudspend.backend.dto.ErrorFila;
import com.cloudspend.backend.dto.ResultadoImportacion;
import com.cloudspend.backend.entity.RecursoCloud;
import com.cloudspend.backend.entity.ServicioCloud;
import com.cloudspend.backend.exception.ImportacionException;
import com.cloudspend.backend.importacion.ConsumoCsvProcesador;
import com.cloudspend.backend.importacion.FilaConsumo;
import com.cloudspend.backend.importacion.FilaPresupuesto;
import com.cloudspend.backend.importacion.LectorCsv;
import com.cloudspend.backend.importacion.LectorCsv.FilaCsv;
import com.cloudspend.backend.importacion.ParseoConsumo;
import com.cloudspend.backend.importacion.ParseoPresupuestos;
import com.cloudspend.backend.importacion.PresupuestoCsvProcesador;
import com.cloudspend.backend.repository.GastoCloudRepository;
import com.cloudspend.backend.repository.MetricaUtilizacionRepository;
import com.cloudspend.backend.repository.PresupuestoRepository;
import com.cloudspend.backend.repository.ServicioCloudRepository;
import com.cloudspend.backend.security.UsuarioActual;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Importa los CSV a la base de datos. Primero valida todo el archivo (las filas con error se rechazan
 * sin detener las demás) y luego guarda las filas válidas en UNA sola transacción con UPSERT, por lo que
 * reimportar el mismo archivo no duplica datos.
 */
@Service
public class ImportacionService {

    private static final int MAX_DETALLES = 100;

    private final ServicioCloudRepository servicioRepository;
    private final RecursoService recursoService;
    private final GastoCloudRepository gastoRepository;
    private final MetricaUtilizacionRepository metricaRepository;
    private final PresupuestoRepository presupuestoRepository;

    private final UsuarioActual usuarioActual;

    public ImportacionService(ServicioCloudRepository servicioRepository,
                              RecursoService recursoService,
                              GastoCloudRepository gastoRepository,
                              MetricaUtilizacionRepository metricaRepository,
                              PresupuestoRepository presupuestoRepository,
                              UsuarioActual usuarioActual) {
        this.usuarioActual = usuarioActual;
        this.servicioRepository = servicioRepository;
        this.recursoService = recursoService;
        this.gastoRepository = gastoRepository;
        this.metricaRepository = metricaRepository;
        this.presupuestoRepository = presupuestoRepository;
    }

    @Transactional
    public ResultadoImportacion importarConsumo(InputStream entrada) {
        List<FilaCsv> filas = leer(entrada);
        Map<String, ServicioCloud> catalogo = cargarCatalogo();
        Long usuarioId = usuarioActual.id();
        ParseoConsumo parseo = ConsumoCsvProcesador.procesar(filas, catalogo::get);

        Map<String, RecursoCloud> recursos = new HashMap<>();
        int metricas = 0;
        for (FilaConsumo f : parseo.validas()) {
            String clave = f.servicio().getCodigo() + "|" + f.recursoId();
            RecursoCloud recurso = recursos.get(clave);
            if (recurso == null) {
                recurso = recursoService.registrarOActualizar(usuarioId, f.servicio(), f.recursoId(), f.nombre(),
                        f.tipoInstancia(), f.region(), f.entorno());
                recursos.put(clave, recurso);
            }
            gastoRepository.upsert(recurso.getId(), f.fecha(), f.costoUsd(), f.cantidadUso(),
                    f.unidadUso() == null ? null : f.unidadUso().name());
            if (f.cpuPct() != null && f.memoriaPct() != null) {
                metricaRepository.upsert(recurso.getId(), f.fecha(), f.cpuPct(), f.memoriaPct());
                metricas++;
            }
        }
        return armarResultado(parseo.filasLeidas(), parseo.validas().size(), recursos.size(), metricas,
                parseo.advertencias(), parseo.errores());
    }

    @Transactional
    public ResultadoImportacion importarPresupuestos(InputStream entrada) {
        List<FilaCsv> filas = leer(entrada);
        Map<String, ServicioCloud> catalogo = cargarCatalogo();
        Long usuarioId = usuarioActual.id();
        ParseoPresupuestos parseo = PresupuestoCsvProcesador.procesar(filas, catalogo::get);

        for (FilaPresupuesto f : parseo.validas()) {
            presupuestoRepository.upsert(usuarioId, f.servicio().getId(), f.periodo(), f.montoUsd());
        }
        return armarResultado(parseo.filasLeidas(), parseo.validas().size(), 0, 0, List.of(), parseo.errores());
    }

    private List<FilaCsv> leer(InputStream entrada) {
        try {
            return LectorCsv.leer(entrada);
        } catch (IOException e) {
            throw new ImportacionException("No se pudo leer el archivo: " + e.getMessage());
        }
    }

    private Map<String, ServicioCloud> cargarCatalogo() {
        Map<String, ServicioCloud> catalogo = new HashMap<>();
        for (ServicioCloud s : servicioRepository.findAll()) {
            catalogo.put(s.getCodigo(), s);
        }
        return catalogo;
    }

    private ResultadoImportacion armarResultado(int leidas, int procesadas, int recursos, int metricas,
                                                List<String> advertencias, List<ErrorFila> errores) {
        boolean truncado = errores.size() > MAX_DETALLES || advertencias.size() > MAX_DETALLES;
        return new ResultadoImportacion(
                leidas, procesadas, errores.size(), recursos, metricas,
                advertencias.stream().limit(MAX_DETALLES).toList(),
                errores.stream().limit(MAX_DETALLES).toList(),
                truncado);
    }
}
