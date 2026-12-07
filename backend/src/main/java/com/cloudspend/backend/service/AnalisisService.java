package com.cloudspend.backend.service;

import java.time.LocalDate;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.cloudspend.backend.dto.ResultadoAnalisis;
import com.cloudspend.backend.motor.MotorAnaliticoClient;
import com.cloudspend.backend.motor.MotorApi.AnalisisRespuesta;
import com.cloudspend.backend.motor.MotorApi.AnalisisSolicitud;

/**
 * Orquesta el análisis en tres pasos independientes: leer la base de datos, consultar el motor de Python
 * y guardar los resultados. Esta clase NO es transaccional a propósito: así no se mantiene una conexión
 * abierta a la base de datos mientras se espera la respuesta HTTP del motor.
 */
@Service
public class AnalisisService {

    private final AnalisisDatosService datosService;
    private final MotorAnaliticoClient motorClient;
    private final AnalisisPersistenciaService persistenciaService;

    public AnalisisService(AnalisisDatosService datosService, MotorAnaliticoClient motorClient,
                           AnalisisPersistenciaService persistenciaService) {
        this.datosService = datosService;
        this.motorClient = motorClient;
        this.persistenciaService = persistenciaService;
    }

    public ResultadoAnalisis ejecutar(LocalDate fechaCorte, LocalDate desde, Map<String, Double> umbrales) {
        AnalisisSolicitud solicitud = datosService.construirSolicitud(fechaCorte, desde, umbrales);
        AnalisisRespuesta respuesta = motorClient.analizar(solicitud);
        return persistenciaService.guardar(respuesta);
    }
}
