package com.cloudspend.backend.controller;

import com.cloudspend.backend.dto.AlertaDto;
import com.cloudspend.backend.dto.CambioEstadoRespuesta;
import com.cloudspend.backend.dto.CambioEstadoSolicitud;
import com.cloudspend.backend.dto.PaginaDto;
import com.cloudspend.backend.enums.EstadoAlerta;
import com.cloudspend.backend.enums.Nivel;
import com.cloudspend.backend.enums.TipoAlerta;
import com.cloudspend.backend.service.AlertaService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/alertas")
public class AlertaController {

    private final AlertaService alertaService;

    public AlertaController(AlertaService alertaService) {
        this.alertaService = alertaService;
    }

    /** Ej: GET /api/alertas?estado=NUEVA&severidad=ALTA&tipo=ANOMALIA_COSTO&servicioId=1&pagina=0&tamano=20 */
    @GetMapping
    public PaginaDto<AlertaDto> listar(
            @RequestParam(name = "estado", required = false) EstadoAlerta estado,
            @RequestParam(name = "severidad", required = false) Nivel severidad,
            @RequestParam(name = "tipo", required = false) TipoAlerta tipo,
            @RequestParam(name = "servicioId", required = false) Integer servicioId,
            @RequestParam(name = "desde", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(name = "hasta", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(name = "pagina", defaultValue = "0") int pagina,
            @RequestParam(name = "tamano", defaultValue = "20") int tamano) {
        return alertaService.listar(estado, severidad, tipo, servicioId, desde, hasta, pagina, tamano);
    }

    /** Ej: PATCH /api/alertas/12/estado   cuerpo: {"estado": "REVISADA"} */
    @PatchMapping("/{id}/estado")
    public CambioEstadoRespuesta cambiarEstado(@PathVariable("id") Long id, @RequestBody CambioEstadoSolicitud cuerpo) {
        return alertaService.cambiarEstado(id, cuerpo.estado());
    }
}
