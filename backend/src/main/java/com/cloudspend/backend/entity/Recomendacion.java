package com.cloudspend.backend.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import com.cloudspend.backend.enums.*;

@Entity
@Table(name = "recomendaciones")
public class Recomendacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recurso_id", nullable = false)
    private RecursoCloud recurso;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoRecomendacion tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Nivel prioridad;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private EstadoRecomendacion estado = EstadoRecomendacion.PENDIENTE;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(nullable = false, columnDefinition = "text")
    private String descripcion;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal ahorroMensualEstimadoUsd = BigDecimal.ZERO;

    @Column(nullable = false)
    private LocalDate fechaAnalisis;

    @Column(insertable = false, updatable = false)
    private Instant generadaEn;

    @Column(insertable = false, updatable = false)
    private Instant actualizadaEn;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public RecursoCloud getRecurso() { return recurso; }
    public void setRecurso(RecursoCloud recurso) { this.recurso = recurso; }

    public TipoRecomendacion getTipo() { return tipo; }
    public void setTipo(TipoRecomendacion tipo) { this.tipo = tipo; }

    public Nivel getPrioridad() { return prioridad; }
    public void setPrioridad(Nivel prioridad) { this.prioridad = prioridad; }

    public EstadoRecomendacion getEstado() { return estado; }
    public void setEstado(EstadoRecomendacion estado) { this.estado = estado; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public BigDecimal getAhorroMensualEstimadoUsd() { return ahorroMensualEstimadoUsd; }
    public void setAhorroMensualEstimadoUsd(BigDecimal ahorroMensualEstimadoUsd) { this.ahorroMensualEstimadoUsd = ahorroMensualEstimadoUsd; }

    public LocalDate getFechaAnalisis() { return fechaAnalisis; }
    public void setFechaAnalisis(LocalDate fechaAnalisis) { this.fechaAnalisis = fechaAnalisis; }

    public Instant getGeneradaEn() { return generadaEn; }
    public void setGeneradaEn(Instant generadaEn) { this.generadaEn = generadaEn; }

    public Instant getActualizadaEn() { return actualizadaEn; }
    public void setActualizadaEn(Instant actualizadaEn) { this.actualizadaEn = actualizadaEn; }

}
