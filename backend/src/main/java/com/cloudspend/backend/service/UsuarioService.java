package com.cloudspend.backend.service;

import com.cloudspend.backend.dto.RegistroSolicitud;
import com.cloudspend.backend.entity.Usuario;
import com.cloudspend.backend.exception.SolicitudInvalidaException;
import com.cloudspend.backend.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Usuario registrar(RegistroSolicitud s) {
        String nombre = s == null || s.nombre() == null ? "" : s.nombre().trim();
        String correo = s == null || s.correo() == null ? "" : s.correo().trim().toLowerCase(Locale.ROOT);
        String clave = s == null || s.clave() == null ? "" : s.clave();
        if (nombre.isEmpty() || nombre.length() > 100) {
            throw new SolicitudInvalidaException("Escribe tu nombre (máximo 100 caracteres).");
        }
        if (correo.length() > 150 || !correo.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new SolicitudInvalidaException("El correo no es válido.");
        }
        if (clave.length() < 8 || clave.length() > 72) {
            throw new SolicitudInvalidaException("La contraseña debe tener entre 8 y 72 caracteres.");
        }
        if (usuarioRepository.existsByCorreo(correo)) {
            throw new SolicitudInvalidaException("Ya existe una cuenta con ese correo.");
        }
        Usuario usuario = new Usuario();
        usuario.setNombre(nombre);
        usuario.setCorreo(correo);
        usuario.setClaveHash(passwordEncoder.encode(clave));
        return usuarioRepository.save(usuario);
    }
}
