package com.cloudspend.backend.controller;

import com.cloudspend.backend.dto.ResultadoImportacion;
import com.cloudspend.backend.exception.ImportacionException;
import com.cloudspend.backend.service.ImportacionService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

@RestController
@RequestMapping("/api/importaciones")
public class ImportacionController {

    private final ImportacionService importacionService;

    public ImportacionController(ImportacionService importacionService) {
        this.importacionService = importacionService;
    }

    /** Importa el CSV de consumo diario (costos y métricas de utilización). Campo del formulario: "archivo". */
    @PostMapping(value = "/consumo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResultadoImportacion importarConsumo(@RequestParam("archivo") MultipartFile archivo) throws IOException {
        validarArchivo(archivo);
        try (InputStream entrada = archivo.getInputStream()) {
            return importacionService.importarConsumo(entrada);
        }
    }

    /** Importa el CSV de presupuestos mensuales por servicio. Campo del formulario: "archivo". */
    @PostMapping(value = "/presupuestos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResultadoImportacion importarPresupuestos(@RequestParam("archivo") MultipartFile archivo)
            throws IOException {
        validarArchivo(archivo);
        try (InputStream entrada = archivo.getInputStream()) {
            return importacionService.importarPresupuestos(entrada);
        }
    }

    private void validarArchivo(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ImportacionException("Adjunta un archivo CSV en el campo 'archivo'.");
        }
    }
}
