package com.cloudspend.backend.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cloudspend.backend.consulta.FiltroJpql;
import com.cloudspend.backend.dto.GastoFila;
import com.cloudspend.backend.dto.PaginaDto;
import com.cloudspend.backend.entity.GastoCloud;
import com.cloudspend.backend.exception.SolicitudInvalidaException;
import com.cloudspend.backend.security.UsuarioActual;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

/** Histórico de gastos con filtros opcionales y paginación. */
@Service
public class GastoConsultaService {

    private final EntityManager em;

    private final UsuarioActual usuarioActual;

    public GastoConsultaService(EntityManager em,
                                UsuarioActual usuarioActual) {
        this.usuarioActual = usuarioActual;
        this.em = em;
    }

    @Transactional(readOnly = true)
    public PaginaDto<GastoFila> listar(LocalDate desde, LocalDate hasta, Integer servicioId, Long recursoId,
                                       int pagina, int tamano) {
        validarPagina(pagina, tamano);
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new SolicitudInvalidaException("'desde' no puede ser posterior a 'hasta'.");
        }
        FiltroJpql filtro = new FiltroJpql()
                .obligatorio("r.usuarioId = :usuarioId", "usuarioId", usuarioActual.id())
                .y("g.fecha >= :desde", "desde", desde)
                .y("g.fecha <= :hasta", "hasta", hasta)
                .y("s.id = :servicioId", "servicioId", servicioId)
                .y("r.id = :recursoId", "recursoId", recursoId);

        TypedQuery<Long> conteo = em.createQuery(
                "select count(g) from GastoCloud g join g.recurso r join r.servicio s where 1=1"
                        + filtro.condiciones(), Long.class);
        filtro.aplicar(conteo);
        long total = conteo.getSingleResult();

        TypedQuery<GastoCloud> consulta = em.createQuery(
                "select g from GastoCloud g join fetch g.recurso r join fetch r.servicio s where 1=1"
                        + filtro.condiciones() + " order by g.fecha desc, r.nombre, g.id", GastoCloud.class);
        filtro.aplicar(consulta);
        consulta.setFirstResult(pagina * tamano);
        consulta.setMaxResults(tamano);

        List<GastoFila> filas = consulta.getResultList().stream().map(this::aFila).toList();
        return PaginaDto.de(filas, pagina, tamano, total);
    }

    private GastoFila aFila(GastoCloud g) {
        return new GastoFila(g.getId(), g.getFecha().toString(), g.getRecurso().getServicio().getId(),
                g.getRecurso().getServicio().getCodigo(), g.getRecurso().getId(), g.getRecurso().getNombre(),
                g.getRecurso().getEntorno().name(), g.getCostoUsd(), g.getCantidadUso(),
                g.getUnidadUso() == null ? null : g.getUnidadUso().name());
    }

    static void validarPagina(int pagina, int tamano) {
        if (pagina < 0) {
            throw new SolicitudInvalidaException("'pagina' no puede ser negativa (la primera es la 0).");
        }
        if (tamano < 1 || tamano > 500) {
            throw new SolicitudInvalidaException("'tamano' debe estar entre 1 y 500.");
        }
    }
}
