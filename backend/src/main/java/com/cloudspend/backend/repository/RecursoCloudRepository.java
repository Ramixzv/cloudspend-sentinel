package com.cloudspend.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cloudspend.backend.entity.RecursoCloud;

public interface RecursoCloudRepository extends JpaRepository<RecursoCloud, Long> {

    Optional<RecursoCloud> findByUsuarioIdAndServicio_IdAndIdentificador(Long usuarioId, Integer servicioId, String identificador);

    List<RecursoCloud> findByUsuarioId(Long usuarioId);
}
