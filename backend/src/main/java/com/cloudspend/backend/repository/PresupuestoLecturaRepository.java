package com.cloudspend.backend.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.repository.Repository;

import com.cloudspend.backend.entity.Presupuesto;

public interface PresupuestoLecturaRepository extends Repository<Presupuesto, Long> {

    /** Presupuestos del usuario cuyo periodo (día 1 de cada mes) está entre las dos fechas, ambas incluidas. */
    List<Presupuesto> findByUsuarioIdAndPeriodoBetween(Long usuarioId, LocalDate desde, LocalDate hasta);

    List<Presupuesto> findByUsuarioId(Long usuarioId);
}
