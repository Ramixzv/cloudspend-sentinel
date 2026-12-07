package com.cloudspend.backend.repository;

import com.cloudspend.backend.entity.ServicioCloud;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ServicioCloudRepository extends JpaRepository<ServicioCloud, Integer> {

    Optional<ServicioCloud> findByCodigo(String codigo);
}
