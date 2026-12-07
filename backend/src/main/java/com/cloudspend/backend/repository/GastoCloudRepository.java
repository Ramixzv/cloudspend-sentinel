package com.cloudspend.backend.repository;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cloudspend.backend.entity.GastoCloud;

public interface GastoCloudRepository extends JpaRepository<GastoCloud, Long> {

    /**
     * UPSERT idempotente: un gasto por (recurso, fecha). Reimportar el mismo CSV no duplica filas.
     * Los valores opcionales (cantidad y unidad) pueden ser null.
     */
    default int upsert(Long recursoId, LocalDate fecha, BigDecimal costoUsd, BigDecimal cantidadUso, String unidadUso) {
        return upsertNativo(recursoId, fecha, costoUsd,
                cantidadUso == null ? "" : cantidadUso.toPlainString(),
                unidadUso == null ? "" : unidadUso);
    }

    /**
     * Consulta real. Los opcionales llegan como texto y "" significa NULL: con PostgreSQL, Hibernate puede
     * enviar un null suelto como bytea y la base lo rechaza; así nunca se envía un null sin tipo.
     */
    @Modifying
    @Query(value = """
            INSERT INTO gastos_cloud (recurso_id, fecha, costo_usd, cantidad_uso, unidad_uso)
            VALUES (:recursoId, :fecha, :costoUsd, CAST(NULLIF(:cantidadUso, '') AS numeric), NULLIF(:unidadUso, ''))
            ON CONFLICT (recurso_id, fecha)
            DO UPDATE SET costo_usd = EXCLUDED.costo_usd,
                          cantidad_uso = EXCLUDED.cantidad_uso,
                          unidad_uso = EXCLUDED.unidad_uso,
                          actualizado_en = now()
            """, nativeQuery = true)
    int upsertNativo(@Param("recursoId") Long recursoId,
                     @Param("fecha") LocalDate fecha,
                     @Param("costoUsd") BigDecimal costoUsd,
                     @Param("cantidadUso") String cantidadUso,
                     @Param("unidadUso") String unidadUso);
}
