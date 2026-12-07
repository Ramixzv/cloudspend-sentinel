package com.cloudspend.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cloudspend.backend.entity.RecursoCloud;
import com.cloudspend.backend.entity.ServicioCloud;
import com.cloudspend.backend.enums.Entorno;
import com.cloudspend.backend.repository.RecursoCloudRepository;

@Service
public class RecursoService {

    private final RecursoCloudRepository recursoRepository;

    public RecursoService(RecursoCloudRepository recursoRepository) {
        this.recursoRepository = recursoRepository;
    }

    /**
     * Busca el recurso por (servicio, identificador); si no existe lo crea.
     * Si existe, actualiza nombre, tipo, region y entorno con los valores recibidos (gana la ultima fila).
     */
    @Transactional
    public RecursoCloud registrarOActualizar(Long usuarioId, ServicioCloud servicio, String identificador, String nombre,
                                             String tipoInstancia, String region, Entorno entorno) {
        RecursoCloud recurso = recursoRepository
                .findByUsuarioIdAndServicio_IdAndIdentificador(usuarioId, servicio.getId(), identificador)
                .orElseGet(RecursoCloud::new);
        recurso.setUsuarioId(usuarioId);
        recurso.setServicio(servicio);
        recurso.setIdentificador(identificador);
        recurso.setNombre(nombre);
        recurso.setTipoInstancia(tipoInstancia == null || tipoInstancia.isBlank() ? null : tipoInstancia);
        recurso.setRegion(region);
        recurso.setEntorno(entorno);
        return recursoRepository.save(recurso);
    }
}
