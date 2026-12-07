package com.cloudspend.backend.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import com.cloudspend.backend.enums.EstadoAlerta;
import com.cloudspend.backend.enums.Nivel;
import com.cloudspend.backend.enums.TipoAlerta;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "alertas")
public class Alerta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "servicio_id", nullable = false)
    private ServicioCloud servicio;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "recurso_id", nullable = true)
    private RecursoCloud recurso;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoAlerta tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Nivel severidad;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private EstadoAlerta estado = EstadoAlerta.NUEVA;

    @Column(nullable = false)
    private LocalDate fechaEvento;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal valorObservado;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal valorEsperado;

    @Column(precision = 8, scale = 3)
    private BigDecimal zScore;

    @Column(precision = 9, scale = 2)
    private BigDecimal variacionPct;

    @Column(nullable = false, columnDefinition = "text")
    private String descripcion;

    @Column(insertable = false, updatable = false)
    private Instant detectadaEn;

    @Column(insertable = false, updatable = false)
    private Instant actualizadaEn;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public ServicioCloud getServicio() { return servicio; }
    public void setServicio(ServicioCloud servicio) { this.servicio = servicio; }

    public RecursoCloud getRecurso() { return recurso; }
    public void setRecurso(RecursoCloud recurso) { this.recurso = recurso; }

    public TipoAlerta getTipo() { return tipo; }
    public void setTipo(TipoAlerta tipo) { this.tipo = tipo; }

    public Nivel getSeveridad() { return severidad; }
    public void setSeveridad(Nivel severidad) { this.severidad = severidad; }

    public EstadoAlerta getEstado() { return estado; }
    public void setEstado(EstadoAlerta estado) { this.estado = estado; }

    public LocalDate getFechaEvento() { return fechaEvento; }
    public void setFechaEvento(LocalDate fechaEvento) { this.fechaEvento = fechaEvento; }

    public BigDecimal getValorObservado() { return valorObservado; }
    public void setValorObservado(BigDecimal valorObservado) { this.valorObservado = valorObservado; }

    public BigDecimal getValorEsperado() { return valorEsperado; }
    public void setValorEsperado(BigDecimal valorEsperado) { this.valorEsperado = valorEsperado; }

    public BigDecimal getZScore() { return zScore; }
    public void setZScore(BigDecimal zScore) { this.zScore = zScore; }

    public BigDecimal getVariacionPct() { return variacionPct; }
    public void setVariacionPct(BigDecimal variacionPct) { this.variacionPct = variacionPct; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public Instant getDetectadaEn() { return detectadaEn; }
    public void setDetectadaEn(Instant detectadaEn) { this.detectadaEn = detectadaEn; }

    public Instant getActualizadaEn() { return actualizadaEn; }
    public void setActualizadaEn(Instant actualizadaEn) { this.actualizadaEn = actualizadaEn; }


    @Column(name = "usuario_id", nullable = false, updatable = false)
    private Long usuarioId;

    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }
}
