package com.cloudspend.backend.controller;

import com.cloudspend.backend.dto.GastoFila;
import com.cloudspend.backend.dto.PaginaDto;
import com.cloudspend.backend.service.GastoConsultaService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/gastos")
public class GastoController {

    private final GastoConsultaService gastoService;

    public GastoController(GastoConsultaService gastoService) {
        this.gastoService = gastoService;
    }

    /** Histórico paginado. Ej: GET /api/gastos?servicioId=1&desde=2026-10-01&hasta=2026-10-31&pagina=0&tamano=50 */
    @GetMapping
    public PaginaDto<GastoFila> listar(
            @RequestParam(name = "desde", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(name = "hasta", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(name = "servicioId", required = false) Integer servicioId,
            @RequestParam(name = "recursoId", required = false) Long recursoId,
            @RequestParam(name = "pagina", defaultValue = "0") int pagina,
            @RequestParam(name = "tamano", defaultValue = "50") int tamano) {
        return gastoService.listar(desde, hasta, servicioId, recursoId, pagina, tamano);
    }
}
