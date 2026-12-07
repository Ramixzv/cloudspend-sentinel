package com.cloudspend.backend.service;

import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cloudspend.backend.consulta.FiltroJpql;
import com.cloudspend.backend.dto.CambioEstadoRespuesta;
import com.cloudspend.backend.dto.RecomendacionDto;
import com.cloudspend.backend.entity.Recomendacion;
import com.cloudspend.backend.enums.EstadoRecomendacion;
import com.cloudspend.backend.enums.Nivel;
import com.cloudspend.backend.enums.TipoRecomendacion;
import com.cloudspend.backend.exception.NoEncontradoException;
import com.cloudspend.backend.exception.SolicitudInvalidaException;
import com.cloudspend.backend.security.UsuarioActual;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

@Service
public class RecomendacionService {

    private final EntityManager em;

    private final UsuarioActual usuarioActual;

    public RecomendacionService(EntityManager em,
                                UsuarioActual usuarioActual) {
        this.usuarioActual = usuarioActual;
        this.em = em;
    }

    /** Lista las recomendaciones (son pocas, no se paginan), de mayor a menor ahorro estimado. */
    @Transactional(readOnly = true)
    public List<RecomendacionDto> listar(EstadoRecomendacion estado, Nivel prioridad, TipoRecomendacion tipo,
                                         Integer servicioId) {
        FiltroJpql filtro = new FiltroJpql()
                .obligatorio("rc.usuarioId = :usuarioId", "usuarioId", usuarioActual.id())
                .y("r.estado = :estado", "estado", estado)
                .y("r.prioridad = :prioridad", "prioridad", prioridad)
                .y("r.tipo = :tipo", "tipo", tipo)
                .y("s.id = :servicioId", "servicioId", servicioId);

        TypedQuery<Recomendacion> consulta = em.createQuery(
                "select r from Recomendacion r join fetch r.recurso rc join fetch rc.servicio s where 1=1"
                        + filtro.condiciones() + " order by r.ahorroMensualEstimadoUsd desc, r.id",
                Recomendacion.class);
        filtro.aplicar(consulta);
        return consulta.getResultList().stream().map(this::aDto).toList();
    }

    @Transactional
    public CambioEstadoRespuesta cambiarEstado(Long id, String estadoTexto) {
        EstadoRecomendacion estado;
        try {
            estado = EstadoRecomendacion.valueOf(estadoTexto == null ? "" : estadoTexto.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new SolicitudInvalidaException("Estado inválido '" + estadoTexto + "'. Usa PENDIENTE, APLICADA o DESCARTADA.");
        }
        int filas = em.createNativeQuery(
                        "UPDATE recomendaciones SET estado = :estado, actualizada_en = now() WHERE id = :id AND recurso_id IN (SELECT id FROM recursos_cloud WHERE usuario_id = :usuarioId)")
                .setParameter("estado", estado.name())
                .setParameter("id", id)
                .setParameter("usuarioId", usuarioActual.id())
                .executeUpdate();
        if (filas == 0) {
            throw new NoEncontradoException("No existe la recomendación " + id + ".");
        }
        return new CambioEstadoRespuesta(id, estado.name());
    }

    private RecomendacionDto aDto(Recomendacion r) {
        return new RecomendacionDto(r.getId(), r.getRecurso().getId(), r.getRecurso().getNombre(),
                r.getRecurso().getServicio().getCodigo(), r.getTipo().name(), r.getPrioridad().name(),
                r.getEstado().name(), r.getTitulo(), r.getDescripcion(), r.getAhorroMensualEstimadoUsd(),
                r.getFechaAnalisis().toString());
    }
}
