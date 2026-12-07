package com.cloudspend.backend.service;

import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cloudspend.backend.exception.SolicitudInvalidaException;
import com.cloudspend.backend.security.UsuarioActual;

import jakarta.persistence.EntityManager;

/** Limpieza de datos para reiniciar una demo. Solo borra los datos del usuario con sesión; nunca el catálogo ni otras cuentas. */
@Service
public class DatosService {

    private static final String RECURSOS_DEL_USUARIO = "(SELECT id FROM recursos_cloud WHERE usuario_id = :u)";

    private final EntityManager em;
    private final UsuarioActual usuarioActual;

    public DatosService(EntityManager em, UsuarioActual usuarioActual) {
        this.em = em;
        this.usuarioActual = usuarioActual;
    }

    /** @param alcance ANALISIS (alertas y recomendaciones) o TODO (también gastos, métricas, presupuestos y recursos) */
    @Transactional
    public String reiniciar(String alcance) {
        String a = alcance == null ? "" : alcance.trim().toUpperCase(Locale.ROOT);
        if (!a.equals("ANALISIS") && !a.equals("TODO")) {
            throw new SolicitudInvalidaException("Alcance inválido '" + alcance + "'. Usa ANALISIS o TODO.");
        }
        Long usuarioId = usuarioActual.id();
        // El orden respeta las claves foráneas: primero lo que depende de los recursos
        borrar("DELETE FROM recomendaciones WHERE recurso_id IN " + RECURSOS_DEL_USUARIO, usuarioId);
        borrar("DELETE FROM alertas WHERE usuario_id = :u", usuarioId);
        if (a.equals("TODO")) {
            borrar("DELETE FROM metricas_utilizacion WHERE recurso_id IN " + RECURSOS_DEL_USUARIO, usuarioId);
            borrar("DELETE FROM gastos_cloud WHERE recurso_id IN " + RECURSOS_DEL_USUARIO, usuarioId);
            borrar("DELETE FROM presupuestos WHERE usuario_id = :u", usuarioId);
            borrar("DELETE FROM recursos_cloud WHERE usuario_id = :u", usuarioId);
        }
        return a;
    }

    private void borrar(String sql, Long usuarioId) {
        em.createNativeQuery(sql).setParameter("u", usuarioId).executeUpdate();
    }
}
