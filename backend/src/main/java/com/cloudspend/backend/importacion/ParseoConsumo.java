package com.cloudspend.backend.importacion;

import java.util.List;

import com.cloudspend.backend.dto.ErrorFila;

/** Resultado de validar el CSV de consumo: filas válidas, errores por fila y advertencias. */
public record ParseoConsumo(int filasLeidas, List<FilaConsumo> validas, List<ErrorFila> errores,
                            List<String> advertencias) {
}
