package com.cloudspend.backend.repository;

import java.util.List;

import org.springframework.data.repository.Repository;

import com.cloudspend.backend.entity.Recomendacion;
import com.cloudspend.backend.enums.EstadoRecomendacion;

public interface RecomendacionLecturaRepository extends Repository<Recomendacion, Long> {

    /** Recomendaciones de los recursos del usuario. */
    List<Recomendacion> findByRecurso_UsuarioIdAndEstado(Long usuarioId, EstadoRecomendacion estado);
}
