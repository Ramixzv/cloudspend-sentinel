package com.cloudspend.backend.security;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.cloudspend.backend.entity.Usuario;
import com.cloudspend.backend.exception.NoAutenticadoException;
import com.cloudspend.backend.repository.UsuarioRepository;

/**
 * Identifica al usuario de la petición en curso. TODA consulta de datos debe filtrar por el id que
 * devuelve {@link #id()}: es lo que impide que una cuenta vea los datos de otra.
 */
@Component
public class UsuarioActual {

    private final UsuarioRepository usuarioRepository;

    public UsuarioActual(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    public Long id() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion == null || !autenticacion.isAuthenticated() || autenticacion instanceof AnonymousAuthenticationToken) {
            throw new NoAutenticadoException("Inicia sesión para continuar.");
        }
        return usuarioRepository.findByCorreo(autenticacion.getName())
                .map(Usuario::getId)
                .orElseThrow(() -> new NoAutenticadoException("Tu sesión ya no es válida. Vuelve a ingresar."));
    }
}
