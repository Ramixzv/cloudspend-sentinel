package com.cloudspend.backend.controller;

import com.cloudspend.backend.dto.CambioEstadoRespuesta;
import com.cloudspend.backend.dto.CambioEstadoSolicitud;
import com.cloudspend.backend.dto.RecomendacionDto;
import com.cloudspend.backend.enums.EstadoRecomendacion;
import com.cloudspend.backend.enums.Nivel;
import com.cloudspend.backend.enums.TipoRecomendacion;
import com.cloudspend.backend.service.RecomendacionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/recomendaciones")
public class RecomendacionController {

    private final RecomendacionService recomendacionService;

    public RecomendacionController(RecomendacionService recomendacionService) {
        this.recomendacionService = recomendacionService;
    }

    /** Ej: GET /api/recomendaciones?estado=PENDIENTE&prioridad=ALTA */
    @GetMapping
    public List<RecomendacionDto> listar(
            @RequestParam(name = "estado", required = false) EstadoRecomendacion estado,
            @RequestParam(name = "prioridad", required = false) Nivel prioridad,
            @RequestParam(name = "tipo", required = false) TipoRecomendacion tipo,
            @RequestParam(name = "servicioId", required = false) Integer servicioId) {
        return recomendacionService.listar(estado, prioridad, tipo, servicioId);
    }

    /** Ej: PATCH /api/recomendaciones/3/estado   cuerpo: {"estado": "APLICADA"} */
    @PatchMapping("/{id}/estado")
    public CambioEstadoRespuesta cambiarEstado(@PathVariable("id") Long id, @RequestBody CambioEstadoSolicitud cuerpo) {
        return recomendacionService.cambiarEstado(id, cuerpo.estado());
    }
}
