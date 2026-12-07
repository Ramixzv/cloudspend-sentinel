package com.cloudspend.backend.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cloudspend.backend.dto.RecursoDto;
import com.cloudspend.backend.repository.RecursoCloudRepository;
import com.cloudspend.backend.security.UsuarioActual;

@Service
public class RecursoConsultaService {

    private final RecursoCloudRepository recursoRepository;

    private final UsuarioActual usuarioActual;

    public RecursoConsultaService(RecursoCloudRepository recursoRepository,
                                  UsuarioActual usuarioActual) {
        this.usuarioActual = usuarioActual;
        this.recursoRepository = recursoRepository;
    }

    /** Recursos de un servicio, o todos si servicioId es null. Pensado para llenar los filtros del frontend. */
    @Transactional(readOnly = true)
    public List<RecursoDto> listar(Integer servicioId) {
        return recursoRepository.findByUsuarioId(usuarioActual.id()).stream()
                .filter(r -> servicioId == null || r.getServicio().getId().equals(servicioId))
                .sorted(java.util.Comparator.comparing(r -> r.getNombre().toLowerCase()))
                .map(r -> new RecursoDto(r.getId(), r.getServicio().getId(), r.getServicio().getCodigo(),
                        r.getIdentificador(), r.getNombre(), r.getTipoInstancia(), r.getRegion(),
                        r.getEntorno().name(), r.isActivo()))
                .toList();
    }
}
