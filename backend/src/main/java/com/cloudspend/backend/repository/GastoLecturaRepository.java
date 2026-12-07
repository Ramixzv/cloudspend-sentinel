package com.cloudspend.backend.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import com.cloudspend.backend.entity.GastoCloud;

/** Consultas de solo lectura de gastos, siempre limitadas al usuario dueño de los recursos. */
public interface GastoLecturaRepository extends Repository<GastoCloud, Long> {

    List<GastoCloud> findByRecurso_UsuarioIdAndFechaBetween(Long usuarioId, LocalDate desde, LocalDate hasta);

    /** Fecha del gasto más reciente del usuario (null si no hay datos). */
    @Query("select max(g.fecha) from GastoCloud g where g.recurso.usuarioId = :usuarioId")
    LocalDate ultimaFecha(@Param("usuarioId") Long usuarioId);
}
