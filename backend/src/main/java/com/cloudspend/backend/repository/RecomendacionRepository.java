package com.cloudspend.backend.repository;

import com.cloudspend.backend.entity.Recomendacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface RecomendacionRepository extends JpaRepository<Recomendacion, Long> {

    /** UPSERT idempotente: como maximo UNA recomendacion PENDIENTE por (recurso, tipo). */
    @Modifying
    @Query(value = """
            INSERT INTO recomendaciones (recurso_id, tipo, prioridad, titulo, descripcion,
                                         ahorro_mensual_estimado_usd, fecha_analisis)
            VALUES (:recursoId, :tipo, :prioridad, :titulo, :descripcion, :ahorro, :fechaAnalisis)
            ON CONFLICT (recurso_id, tipo) WHERE estado = 'PENDIENTE'
            DO UPDATE SET prioridad = EXCLUDED.prioridad,
                          titulo = EXCLUDED.titulo,
                          descripcion = EXCLUDED.descripcion,
                          ahorro_mensual_estimado_usd = EXCLUDED.ahorro_mensual_estimado_usd,
                          fecha_analisis = EXCLUDED.fecha_analisis,
                          actualizada_en = now()
            """, nativeQuery = true)
    int upsert(@Param("recursoId") Long recursoId,
               @Param("tipo") String tipo,
               @Param("prioridad") String prioridad,
               @Param("titulo") String titulo,
               @Param("descripcion") String descripcion,
               @Param("ahorro") BigDecimal ahorro,
               @Param("fechaAnalisis") LocalDate fechaAnalisis);
}
