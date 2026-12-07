package com.cloudspend.backend.repository;

import com.cloudspend.backend.entity.MetricaUtilizacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface MetricaUtilizacionRepository extends JpaRepository<MetricaUtilizacion, Long> {

    /** UPSERT idempotente: una metrica por (recurso, fecha). */
    @Modifying
    @Query(value = """
            INSERT INTO metricas_utilizacion (recurso_id, fecha, cpu_promedio_pct, memoria_promedio_pct)
            VALUES (:recursoId, :fecha, :cpuPct, :memoriaPct)
            ON CONFLICT (recurso_id, fecha)
            DO UPDATE SET cpu_promedio_pct = EXCLUDED.cpu_promedio_pct,
                          memoria_promedio_pct = EXCLUDED.memoria_promedio_pct,
                          actualizado_en = now()
            """, nativeQuery = true)
    int upsert(@Param("recursoId") Long recursoId,
               @Param("fecha") LocalDate fecha,
               @Param("cpuPct") BigDecimal cpuPct,
               @Param("memoriaPct") BigDecimal memoriaPct);
}
