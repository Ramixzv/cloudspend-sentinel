package com.cloudspend.backend.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cloudspend.backend.dto.ResultadoAnalisis;
import com.cloudspend.backend.entity.RecursoCloud;
import com.cloudspend.backend.enums.Nivel;
import com.cloudspend.backend.enums.TipoAlerta;
import com.cloudspend.backend.enums.TipoRecomendacion;
import com.cloudspend.backend.exception.MotorAnaliticoException;
import com.cloudspend.backend.motor.MotorApi.AlertaMotor;
import com.cloudspend.backend.motor.MotorApi.AnalisisRespuesta;
import com.cloudspend.backend.motor.MotorApi.RecomendacionMotor;
import com.cloudspend.backend.repository.AlertaRepository;
import com.cloudspend.backend.repository.RecomendacionRepository;
import com.cloudspend.backend.repository.RecursoCloudRepository;
import com.cloudspend.backend.security.UsuarioActual;

/**
 * Guarda las alertas y recomendaciones que devolvió el motor, con UPSERT, en una sola transacción.
 * Si algo viene mal (tipo desconocido, fecha inválida, recurso ajeno) se revierte todo y no queda un
 * resultado a medias. Por seguridad, solo se aceptan recursos que pertenecen al usuario con sesión.
 */
@Service
public class AnalisisPersistenciaService {

    private final AlertaRepository alertaRepository;
    private final RecomendacionRepository recomendacionRepository;
    private final RecursoCloudRepository recursoRepository;
    private final UsuarioActual usuarioActual;

    public AnalisisPersistenciaService(AlertaRepository alertaRepository,
                                       RecomendacionRepository recomendacionRepository,
                                       RecursoCloudRepository recursoRepository,
                                       UsuarioActual usuarioActual) {
        this.alertaRepository = alertaRepository;
        this.recomendacionRepository = recomendacionRepository;
        this.recursoRepository = recursoRepository;
        this.usuarioActual = usuarioActual;
    }

    @Transactional
    public ResultadoAnalisis guardar(AnalisisRespuesta respuesta) {
        Long usuarioId = usuarioActual.id();
        Set<Long> propios = recursoRepository.findByUsuarioId(usuarioId).stream()
                .map(RecursoCloud::getId).collect(Collectors.toSet());
        Map<String, Long> porSeveridad = new TreeMap<>();
        Map<String, Long> porTipo = new TreeMap<>();
        try {
            for (AlertaMotor a : respuesta.alertas()) {
                exigirPropio(propios, a.recursoId());
                String tipo = TipoAlerta.valueOf(a.tipo()).name();
                String severidad = Nivel.valueOf(a.severidad()).name();
                alertaRepository.upsert(usuarioId, a.servicioId(), a.recursoId(), tipo, severidad,
                        LocalDate.parse(a.fechaEvento()),
                        escala(a.valorObservado(), 2), escala(a.valorEsperado(), 2),
                        escala(a.zScore(), 3), escala(a.variacionPct(), 2), a.descripcion());
                porSeveridad.merge(severidad, 1L, Long::sum);
                porTipo.merge(tipo, 1L, Long::sum);
            }
            for (RecomendacionMotor r : respuesta.recomendaciones()) {
                if (r.recursoId() == null) {
                    throw new IllegalArgumentException("una recomendación llegó sin recurso");
                }
                exigirPropio(propios, r.recursoId());
                String tipo = TipoRecomendacion.valueOf(r.tipo()).name();
                String prioridad = Nivel.valueOf(r.prioridad()).name();
                recomendacionRepository.upsert(r.recursoId(), tipo, prioridad, r.titulo(), r.descripcion(),
                        escala(r.ahorroMensualEstimadoUsd(), 2), LocalDate.parse(r.fechaAnalisis()));
            }
        } catch (IllegalArgumentException | DateTimeParseException | NullPointerException e) {
            // IllegalArgumentException: tipo o nivel desconocido; DateTimeParseException: fecha inválida
            throw new MotorAnaliticoException(502, "El motor analítico devolvió datos que no se pueden guardar: "
                    + e.getMessage());
        }
        return new ResultadoAnalisis(respuesta.resumen().fechaCorte(), respuesta.resumen().desde(),
                respuesta.resumen().filasGastos(), respuesta.alertas().size(), respuesta.recomendaciones().size(),
                porSeveridad, porTipo);
    }

    /** Un recurso null es válido (alertas de presupuesto); si viene, debe ser del usuario. */
    private static void exigirPropio(Set<Long> propios, Long recursoId) {
        if (recursoId != null && !propios.contains(recursoId)) {
            throw new MotorAnaliticoException(502, "El motor analítico devolvió un recurso que no pertenece a tu cuenta.");
        }
    }

    private static BigDecimal escala(BigDecimal valor, int decimales) {
        return valor == null ? null : valor.setScale(decimales, RoundingMode.HALF_UP);
    }
}
