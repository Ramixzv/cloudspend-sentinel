package com.cloudspend.backend.controller;

import com.cloudspend.backend.dto.RegistroSolicitud;
import com.cloudspend.backend.entity.Usuario;
import com.cloudspend.backend.exception.NoEncontradoException;
import com.cloudspend.backend.repository.UsuarioRepository;
import com.cloudspend.backend.service.UsuarioService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** El inicio y cierre de sesión (/api/auth/login y /logout) los maneja Spring Security. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UsuarioService usuarioService;
    private final UsuarioRepository usuarioRepository;

    public AuthController(UsuarioService usuarioService, UsuarioRepository usuarioRepository) {
        this.usuarioService = usuarioService;
        this.usuarioRepository = usuarioRepository;
    }

    /** Cuerpo: {"nombre":"Ana","correo":"ana@correo.com","clave":"minimo8caracteres"} */
    @PostMapping("/registro")
    public Map<String, String> registrar(@RequestBody RegistroSolicitud cuerpo) {
        usuarioService.registrar(cuerpo);
        return Map.of("mensaje", "Cuenta creada");
    }

    /** Datos del usuario con sesión iniciada (401 si no hay sesión). */
    @GetMapping("/yo")
    public Map<String, String> yo(Authentication autenticacion) {
        Usuario u = usuarioRepository.findByCorreo(autenticacion.getName())
                .orElseThrow(() -> new NoEncontradoException("Usuario no encontrado."));
        return Map.of("nombre", u.getNombre(), "correo", u.getCorreo());
    }
}
