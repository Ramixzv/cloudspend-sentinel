package com.cloudspend.backend.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import com.cloudspend.backend.dto.GastoDiarioServicio;
import com.cloudspend.backend.dto.GastoPorRecurso;
import com.cloudspend.backend.entity.GastoCloud;

/**
 * Consultas agregadas de gasto, siempre limitadas al usuario. Todo el dashboard se calcula a partir de
 * estas dos consultas, agrupando después en Java.
 */
public interface GastoAgregadoRepository extends Repository<GastoCloud, Long> {

    @Query("""
            select new com.cloudspend.backend.dto.GastoDiarioServicio(r.servicio.id, g.fecha, sum(g.costoUsd))
            from GastoCloud g join g.recurso r
            where r.usuarioId = :usuarioId and g.fecha between :desde and :hasta
            group by r.servicio.id, g.fecha
            """)
    List<GastoDiarioServicio> diarioPorServicio(@Param("usuarioId") Long usuarioId,
                                                @Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);

    @Query("""
            select new com.cloudspend.backend.dto.GastoPorRecurso(g.recurso.id, sum(g.costoUsd))
            from GastoCloud g join g.recurso r
            where r.usuarioId = :usuarioId and g.fecha between :desde and :hasta
            group by g.recurso.id
            """)
    List<GastoPorRecurso> totalPorRecurso(@Param("usuarioId") Long usuarioId,
                                          @Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);
}
