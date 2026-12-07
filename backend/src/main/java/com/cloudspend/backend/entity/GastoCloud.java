package com.cloudspend.backend.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import com.cloudspend.backend.enums.*;

@Entity
@Table(name = "gastos_cloud")
public class GastoCloud {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recurso_id", nullable = false)
    private RecursoCloud recurso;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal costoUsd;

    @Column(precision = 14, scale = 3)
    private BigDecimal cantidadUso;

    @Enumerated(EnumType.STRING)
    @Column(nullable = true, length = 10)
    private UnidadUso unidadUso;

    @Column(insertable = false, updatable = false)
    private Instant creadoEn;

    @Column(insertable = false, updatable = false)
    private Instant actualizadoEn;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public RecursoCloud getRecurso() { return recurso; }
    public void setRecurso(RecursoCloud recurso) { this.recurso = recurso; }

    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }

    public BigDecimal getCostoUsd() { return costoUsd; }
    public void setCostoUsd(BigDecimal costoUsd) { this.costoUsd = costoUsd; }

    public BigDecimal getCantidadUso() { return cantidadUso; }
    public void setCantidadUso(BigDecimal cantidadUso) { this.cantidadUso = cantidadUso; }

    public UnidadUso getUnidadUso() { return unidadUso; }
    public void setUnidadUso(UnidadUso unidadUso) { this.unidadUso = unidadUso; }

    public Instant getCreadoEn() { return creadoEn; }
    public void setCreadoEn(Instant creadoEn) { this.creadoEn = creadoEn; }

    public Instant getActualizadoEn() { return actualizadoEn; }
    public void setActualizadoEn(Instant actualizadoEn) { this.actualizadoEn = actualizadoEn; }

}
