package com.cloudspend.backend.controller;

import com.cloudspend.backend.exception.SolicitudInvalidaException;
import com.cloudspend.backend.service.DatosService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/datos")
public class DatosController {

    private final DatosService datosService;

    public DatosController(DatosService datosService) {
        this.datosService = datosService;
    }

    /** Ej: DELETE /api/datos?alcance=ANALISIS&confirmar=true   (alcance: ANALISIS o TODO) */
    @DeleteMapping
    public Map<String, String> reiniciar(@RequestParam(name = "alcance") String alcance,
                                         @RequestParam(name = "confirmar", defaultValue = "false") boolean confirmar) {
        if (!confirmar) {
            throw new SolicitudInvalidaException("Para borrar datos agrega confirmar=true.");
        }
        return Map.of("alcance", datosService.reiniciar(alcance), "mensaje", "Datos borrados");
    }
}
