package com.cloudspend.backend.entity;

import java.time.Instant;

import com.cloudspend.backend.enums.Entorno;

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
@Table(name = "recursos_cloud")
public class RecursoCloud {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "servicio_id", nullable = false)
    private ServicioCloud servicio;

    @Column(nullable = false, length = 100)
    private String identificador;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(length = 50)
    private String tipoInstancia;

    @Column(nullable = false, length = 30)
    private String region;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Entorno entorno;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(insertable = false, updatable = false)
    private Instant creadoEn;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public ServicioCloud getServicio() { return servicio; }
    public void setServicio(ServicioCloud servicio) { this.servicio = servicio; }

    public String getIdentificador() { return identificador; }
    public void setIdentificador(String identificador) { this.identificador = identificador; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getTipoInstancia() { return tipoInstancia; }
    public void setTipoInstancia(String tipoInstancia) { this.tipoInstancia = tipoInstancia; }

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }

    public Entorno getEntorno() { return entorno; }
    public void setEntorno(Entorno entorno) { this.entorno = entorno; }

    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }

    public Instant getCreadoEn() { return creadoEn; }
    public void setCreadoEn(Instant creadoEn) { this.creadoEn = creadoEn; }


    @Column(name = "usuario_id", nullable = false, updatable = false)
    private Long usuarioId;

    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }
}
