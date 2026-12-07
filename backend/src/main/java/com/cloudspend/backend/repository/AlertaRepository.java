package com.cloudspend.backend.repository;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cloudspend.backend.entity.Alerta;

public interface AlertaRepository extends JpaRepository<Alerta, Long> {

    /**
     * UPSERT idempotente: una alerta por (usuario, tipo, servicio, recurso, día).
     * Al reanalizar se actualizan los números pero NO el estado (NUEVA / REVISADA / DESCARTADA).
     * recursoId, zScore y variacionPct pueden ser null.
     */
    default int upsert(Long usuarioId, Integer servicioId, Long recursoId, String tipo, String severidad,
                       LocalDate fechaEvento, BigDecimal valorObservado, BigDecimal valorEsperado,
                       BigDecimal zScore, BigDecimal variacionPct, String descripcion) {
        return upsertNativo(usuarioId, servicioId,
                recursoId == null ? "" : recursoId.toString(),
                tipo, severidad, fechaEvento, valorObservado, valorEsperado,
                zScore == null ? "" : zScore.toPlainString(),
                variacionPct == null ? "" : variacionPct.toPlainString(),
                descripcion);
    }

    /** Consulta real. Los opcionales llegan como texto y "" significa NULL (evita enviar un null sin tipo). */
    @Modifying
    @Query(value = """
            INSERT INTO alertas (usuario_id, servicio_id, recurso_id, tipo, severidad, fecha_evento,
                                 valor_observado, valor_esperado, z_score, variacion_pct, descripcion)
            VALUES (:usuarioId, :servicioId, CAST(NULLIF(:recursoId, '') AS bigint), :tipo, :severidad, :fechaEvento,
                    :valorObservado, :valorEsperado, CAST(NULLIF(:zScore, '') AS numeric),
                    CAST(NULLIF(:variacionPct, '') AS numeric), :descripcion)
            ON CONFLICT (usuario_id, tipo, servicio_id, COALESCE(recurso_id, 0), fecha_evento)
            DO UPDATE SET severidad = EXCLUDED.severidad,
                          valor_observado = EXCLUDED.valor_observado,
                          valor_esperado = EXCLUDED.valor_esperado,
                          z_score = EXCLUDED.z_score,
                          variacion_pct = EXCLUDED.variacion_pct,
                          descripcion = EXCLUDED.descripcion,
                          actualizada_en = now()
            """, nativeQuery = true)
    int upsertNativo(@Param("usuarioId") Long usuarioId,
                     @Param("servicioId") Integer servicioId,
                     @Param("recursoId") String recursoId,
                     @Param("tipo") String tipo,
                     @Param("severidad") String severidad,
                     @Param("fechaEvento") LocalDate fechaEvento,
                     @Param("valorObservado") BigDecimal valorObservado,
                     @Param("valorEsperado") BigDecimal valorEsperado,
                     @Param("zScore") String zScore,
                     @Param("variacionPct") String variacionPct,
                     @Param("descripcion") String descripcion);
}
