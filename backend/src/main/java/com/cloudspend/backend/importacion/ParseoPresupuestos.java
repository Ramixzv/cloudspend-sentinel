package com.cloudspend.backend.importacion;

import java.util.List;

import com.cloudspend.backend.dto.ErrorFila;

public record ParseoPresupuestos(int filasLeidas, List<FilaPresupuesto> validas, List<ErrorFila> errores) {
}
