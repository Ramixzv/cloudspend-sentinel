package com.cloudspend.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;
import com.cloudspend.backend.enums.*;

@Entity
@Table(name = "servicios_cloud")
public class ServicioCloud {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 20)
    private String codigo;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CategoriaServicio categoria;

    @Column(nullable = false)
    private boolean mideUtilizacion = false;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(insertable = false, updatable = false)
    private Instant creadoEn;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public CategoriaServicio getCategoria() { return categoria; }
    public void setCategoria(CategoriaServicio categoria) { this.categoria = categoria; }

    public boolean isMideUtilizacion() { return mideUtilizacion; }
    public void setMideUtilizacion(boolean mideUtilizacion) { this.mideUtilizacion = mideUtilizacion; }

    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }

    public Instant getCreadoEn() { return creadoEn; }
    public void setCreadoEn(Instant creadoEn) { this.creadoEn = creadoEn; }

}
