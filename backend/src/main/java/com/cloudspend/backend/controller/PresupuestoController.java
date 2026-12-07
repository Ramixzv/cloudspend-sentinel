package com.cloudspend.backend.controller;

import com.cloudspend.backend.dto.PresupuestoEdicionSolicitud;
import com.cloudspend.backend.dto.PresupuestoVsGasto;
import com.cloudspend.backend.service.PresupuestoConsultaService;
import com.cloudspend.backend.service.PresupuestoEdicionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/presupuestos")
public class PresupuestoController {

    private final PresupuestoConsultaService consultaService;
    private final PresupuestoEdicionService edicionService;

    public PresupuestoController(PresupuestoConsultaService consultaService, PresupuestoEdicionService edicionService) {
        this.consultaService = consultaService;
        this.edicionService = edicionService;
    }

    /** Presupuesto vs gasto por mes y servicio. Ej: GET /api/presupuestos/comparacion?desde=2026-01&hasta=2026-10 */
    @GetMapping("/comparacion")
    public List<PresupuestoVsGasto> comparacion(@RequestParam(name = "desde", required = false) String desde,
                                                @RequestParam(name = "hasta", required = false) String hasta) {
        return consultaService.comparacion(desde, hasta);
    }

    /** Define el presupuesto de un servicio. Cuerpo: {"servicioId":1,"desdeMes":"2026-11","hastaMes":"2027-03","montoUsd":600} */
    @PutMapping
    public Map<String, Integer> guardar(@RequestBody PresupuestoEdicionSolicitud cuerpo) {
        return Map.of("mesesActualizados", edicionService.guardar(cuerpo));
    }
}
