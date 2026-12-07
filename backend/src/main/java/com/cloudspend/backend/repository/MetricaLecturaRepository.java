package com.cloudspend.backend.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.repository.Repository;

import com.cloudspend.backend.entity.MetricaUtilizacion;

/** Consultas de solo lectura de métricas, siempre limitadas al usuario dueño de los recursos. */
public interface MetricaLecturaRepository extends Repository<MetricaUtilizacion, Long> {

    List<MetricaUtilizacion> findByRecurso_UsuarioIdAndFechaBetween(Long usuarioId, LocalDate desde, LocalDate hasta);
}
