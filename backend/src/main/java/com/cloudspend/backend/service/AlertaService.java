package com.cloudspend.backend.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cloudspend.backend.consulta.FiltroJpql;
import com.cloudspend.backend.dto.AlertaDto;
import com.cloudspend.backend.dto.CambioEstadoRespuesta;
import com.cloudspend.backend.dto.PaginaDto;
import com.cloudspend.backend.entity.Alerta;
import com.cloudspend.backend.enums.EstadoAlerta;
import com.cloudspend.backend.enums.Nivel;
import com.cloudspend.backend.enums.TipoAlerta;
import com.cloudspend.backend.exception.NoEncontradoException;
import com.cloudspend.backend.exception.SolicitudInvalidaException;
import com.cloudspend.backend.security.UsuarioActual;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

@Service
public class AlertaService {

    private final EntityManager em;

    private final UsuarioActual usuarioActual;

    public AlertaService(EntityManager em,
                         UsuarioActual usuarioActual) {
        this.usuarioActual = usuarioActual;
        this.em = em;
    }

    @Transactional(readOnly = true)
    public PaginaDto<AlertaDto> listar(EstadoAlerta estado, Nivel severidad, TipoAlerta tipo, Integer servicioId,
                                       LocalDate desde, LocalDate hasta, int pagina, int tamano) {
        GastoConsultaService.validarPagina(pagina, tamano);
        FiltroJpql filtro = new FiltroJpql()
                .obligatorio("a.usuarioId = :usuarioId", "usuarioId", usuarioActual.id())
                .y("a.estado = :estado", "estado", estado)
                .y("a.severidad = :severidad", "severidad", severidad)
                .y("a.tipo = :tipo", "tipo", tipo)
                .y("s.id = :servicioId", "servicioId", servicioId)
                .y("a.fechaEvento >= :desde", "desde", desde)
                .y("a.fechaEvento <= :hasta", "hasta", hasta);

        TypedQuery<Long> conteo = em.createQuery(
                "select count(a) from Alerta a join a.servicio s where 1=1" + filtro.condiciones(), Long.class);
        filtro.aplicar(conteo);
        long total = conteo.getSingleResult();

        TypedQuery<Alerta> consulta = em.createQuery(
                "select a from Alerta a join fetch a.servicio s left join fetch a.recurso where 1=1"
                        + filtro.condiciones() + " order by a.fechaEvento desc, a.id desc", Alerta.class);
        filtro.aplicar(consulta);
        consulta.setFirstResult(pagina * tamano);
        consulta.setMaxResults(tamano);

        List<AlertaDto> filas = consulta.getResultList().stream().map(this::aDto).toList();
        return PaginaDto.de(filas, pagina, tamano, total);
    }

    @Transactional
    public CambioEstadoRespuesta cambiarEstado(Long id, String estadoTexto) {
        EstadoAlerta estado;
        try {
            estado = EstadoAlerta.valueOf(estadoTexto == null ? "" : estadoTexto.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new SolicitudInvalidaException("Estado inválido '" + estadoTexto + "'. Usa NUEVA, REVISADA o DESCARTADA.");
        }
        int filas = em.createNativeQuery("UPDATE alertas SET estado = :estado, actualizada_en = now() WHERE id = :id AND usuario_id = :usuarioId")
                .setParameter("estado", estado.name())
                .setParameter("id", id)
                .setParameter("usuarioId", usuarioActual.id())
                .executeUpdate();
        if (filas == 0) {
            throw new NoEncontradoException("No existe la alerta " + id + ".");
        }
        return new CambioEstadoRespuesta(id, estado.name());
    }

    private AlertaDto aDto(Alerta a) {
        return new AlertaDto(a.getId(), a.getServicio().getId(), a.getServicio().getCodigo(),
                a.getRecurso() == null ? null : a.getRecurso().getId(),
                a.getRecurso() == null ? null : a.getRecurso().getNombre(),
                a.getTipo().name(), a.getSeveridad().name(), a.getEstado().name(), a.getFechaEvento().toString(),
                a.getValorObservado(), a.getValorEsperado(), a.getZScore(), a.getVariacionPct(),
                a.getDescripcion(), a.getDetectadaEn() == null ? null : a.getDetectadaEn().toString());
    }
}
