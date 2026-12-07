package com.cloudspend.backend.controller;

import com.cloudspend.backend.dto.Evolucion;
import com.cloudspend.backend.dto.RecursoGasto;
import com.cloudspend.backend.dto.ResumenDashboard;
import com.cloudspend.backend.service.DashboardService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /** Tarjetas del dashboard. Ej: GET /api/dashboard/resumen?mes=2026-10 (sin mes: el del gasto más reciente). */
    @GetMapping("/resumen")
    public ResumenDashboard resumen(@RequestParam(name = "mes", required = false) String mes) {
        return dashboardService.resumen(mes);
    }

    /** Serie para los gráficos. Ej: GET /api/dashboard/evolucion?agrupacion=DIA&desde=2026-10-01&hasta=2026-10-31 */
    @GetMapping("/evolucion")
    public Evolucion evolucion(
            @RequestParam(name = "agrupacion", required = false) String agrupacion,
            @RequestParam(name = "desde", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(name = "hasta", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return dashboardService.evolucion(agrupacion, desde, hasta);
    }

    /** Recursos que más gastan. Ej: GET /api/dashboard/top-recursos?mes=2026-10&limite=5 */
    @GetMapping("/top-recursos")
    public List<RecursoGasto> topRecursos(@RequestParam(name = "mes", required = false) String mes,
                                          @RequestParam(name = "limite", required = false) Integer limite) {
        return dashboardService.topRecursos(mes, limite);
    }
}
