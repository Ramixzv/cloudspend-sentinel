package com.cloudspend.backend.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cloudspend.backend.consulta.Periodos;
import com.cloudspend.backend.dto.PresupuestoEdicionSolicitud;
import com.cloudspend.backend.exception.NoEncontradoException;
import com.cloudspend.backend.exception.SolicitudInvalidaException;
import com.cloudspend.backend.repository.PresupuestoRepository;
import com.cloudspend.backend.repository.ServicioCloudRepository;
import com.cloudspend.backend.security.UsuarioActual;

@Service
public class PresupuestoEdicionService {

    private static final BigDecimal MAXIMO = new BigDecimal("9999999999.99");
    private static final int MAX_MESES = 36;

    private final PresupuestoRepository presupuestoRepository;
    private final ServicioCloudRepository servicioRepository;

    private final UsuarioActual usuarioActual;

    public PresupuestoEdicionService(PresupuestoRepository presupuestoRepository,
                                     ServicioCloudRepository servicioRepository,
                                     UsuarioActual usuarioActual) {
        this.usuarioActual = usuarioActual;
        this.presupuestoRepository = presupuestoRepository;
        this.servicioRepository = servicioRepository;
    }

    /** Crea o actualiza (UPSERT) el presupuesto de cada mes del rango. Devuelve cuántos meses se guardaron. */
    @Transactional
    public int guardar(PresupuestoEdicionSolicitud s) {
        Long usuarioId = usuarioActual.id();
        if (s == null || s.servicioId() == null || s.montoUsd() == null || s.desdeMes() == null || s.desdeMes().isBlank()) {
            throw new SolicitudInvalidaException("Faltan datos: servicioId, desdeMes y montoUsd son obligatorios.");
        }
        if (!servicioRepository.existsById(s.servicioId())) {
            throw new NoEncontradoException("No existe el servicio " + s.servicioId() + ".");
        }
        BigDecimal monto = s.montoUsd().setScale(2, RoundingMode.HALF_UP);
        if (monto.signum() <= 0 || monto.compareTo(MAXIMO) > 0) {
            throw new SolicitudInvalidaException("El monto debe ser mayor que 0 y no superar " + MAXIMO.toPlainString() + ".");
        }
        YearMonth desde = Periodos.mes(s.desdeMes());
        YearMonth hasta = s.hastaMes() == null || s.hastaMes().isBlank() ? desde : Periodos.mes(s.hastaMes());
        if (hasta.isBefore(desde)) {
            throw new SolicitudInvalidaException("'hasta' no puede ser anterior a 'desde'.");
        }
        if (ChronoUnit.MONTHS.between(desde, hasta) + 1 > MAX_MESES) {
            throw new SolicitudInvalidaException("El rango no puede superar " + MAX_MESES + " meses.");
        }
        int guardados = 0;
        for (YearMonth m = desde; !m.isAfter(hasta); m = m.plusMonths(1)) {
            presupuestoRepository.upsert(usuarioId, s.servicioId(), m.atDay(1), monto);
            guardados++;
        }
        return guardados;
    }
}
