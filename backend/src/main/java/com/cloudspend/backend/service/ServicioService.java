package com.cloudspend.backend.service;

import com.cloudspend.backend.dto.ServicioDto;
import com.cloudspend.backend.entity.ServicioCloud;
import com.cloudspend.backend.repository.ServicioCloudRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ServicioService {

    private final ServicioCloudRepository servicioRepository;

    public ServicioService(ServicioCloudRepository servicioRepository) {
        this.servicioRepository = servicioRepository;
    }

    @Transactional(readOnly = true)
    public List<ServicioDto> listar() {
        return servicioRepository.findAll().stream()
                .map(s -> new ServicioDto(s.getId(), s.getCodigo(), s.getNombre(),
                        s.getCategoria(), s.isMideUtilizacion()))
                .toList();
    }

    /** Busca un servicio por su codigo (EC2, RDS, S3, CLOUDFRONT). Usado por la importacion del CSV. */
    @Transactional(readOnly = true)
    public ServicioCloud obtenerPorCodigo(String codigo) {
        String normalizado = codigo == null ? "" : codigo.trim().toUpperCase();
        return servicioRepository.findByCodigo(normalizado)
                .orElseThrow(() -> new IllegalArgumentException("Servicio no existe en el catalogo: " + codigo));
    }
}
