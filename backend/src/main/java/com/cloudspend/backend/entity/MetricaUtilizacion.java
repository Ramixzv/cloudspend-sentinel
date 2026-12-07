package com.cloudspend.backend.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import com.cloudspend.backend.enums.*;

@Entity
@Table(name = "metricas_utilizacion")
public class MetricaUtilizacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recurso_id", nullable = false)
    private RecursoCloud recurso;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal cpuPromedioPct;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal memoriaPromedioPct;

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

    public BigDecimal getCpuPromedioPct() { return cpuPromedioPct; }
    public void setCpuPromedioPct(BigDecimal cpuPromedioPct) { this.cpuPromedioPct = cpuPromedioPct; }

    public BigDecimal getMemoriaPromedioPct() { return memoriaPromedioPct; }
    public void setMemoriaPromedioPct(BigDecimal memoriaPromedioPct) { this.memoriaPromedioPct = memoriaPromedioPct; }

    public Instant getCreadoEn() { return creadoEn; }
    public void setCreadoEn(Instant creadoEn) { this.creadoEn = creadoEn; }

    public Instant getActualizadoEn() { return actualizadoEn; }
    public void setActualizadoEn(Instant actualizadoEn) { this.actualizadoEn = actualizadoEn; }

}
