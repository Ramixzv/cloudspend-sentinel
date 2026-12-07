package com.cloudspend.backend.repository;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cloudspend.backend.entity.Presupuesto;

public interface PresupuestoRepository extends JpaRepository<Presupuesto, Long> {

    /** UPSERT idempotente: un presupuesto por (usuario, servicio, mes). El periodo debe ser el día 1 del mes. */
    @Modifying
    @Query(value = """
            INSERT INTO presupuestos (usuario_id, servicio_id, periodo, monto_usd)
            VALUES (:usuarioId, :servicioId, :periodo, :montoUsd)
            ON CONFLICT (usuario_id, servicio_id, periodo)
            DO UPDATE SET monto_usd = EXCLUDED.monto_usd,
                          actualizado_en = now()
            """, nativeQuery = true)
    int upsert(@Param("usuarioId") Long usuarioId,
               @Param("servicioId") Integer servicioId,
               @Param("periodo") LocalDate periodo,
               @Param("montoUsd") BigDecimal montoUsd);
}
