package com.cloudspend.backend.controller;

import com.cloudspend.backend.dto.RecursoDto;
import com.cloudspend.backend.service.RecursoConsultaService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/recursos")
public class RecursoController {

    private final RecursoConsultaService recursoService;

    public RecursoController(RecursoConsultaService recursoService) {
        this.recursoService = recursoService;
    }

    /** Ej: GET /api/recursos?servicioId=1 */
    @GetMapping
    public List<RecursoDto> listar(@RequestParam(name = "servicioId", required = false) Integer servicioId) {
        return recursoService.listar(servicioId);
    }
}
