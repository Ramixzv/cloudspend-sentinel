package com.cloudspend.backend.controller;

import com.cloudspend.backend.dto.ResultadoAnalisis;
import com.cloudspend.backend.service.AnalisisService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/analisis")
public class AnalisisController {

    private final AnalisisService analisisService;

    public AnalisisController(AnalisisService analisisService) {
        this.analisisService = analisisService;
    }


    @PostMapping
    public ResultadoAnalisis ejecutar(
            @RequestParam(name = "fechaCorte", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaCorte,
            @RequestParam(name = "desde", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestBody(required = false) Map<String, Double> umbrales) {
        return analisisService.ejecutar(fechaCorte, desde, umbrales);
    }
}
