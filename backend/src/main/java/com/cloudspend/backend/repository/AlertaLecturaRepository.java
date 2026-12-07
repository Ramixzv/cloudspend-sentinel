package com.cloudspend.backend.repository;

import org.springframework.data.repository.Repository;

import com.cloudspend.backend.entity.Alerta;
import com.cloudspend.backend.enums.EstadoAlerta;

public interface AlertaLecturaRepository extends Repository<Alerta, Long> {

    long countByUsuarioIdAndEstado(Long usuarioId, EstadoAlerta estado);
}
