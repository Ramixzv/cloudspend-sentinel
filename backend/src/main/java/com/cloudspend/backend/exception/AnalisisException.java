package com.cloudspend.backend.exception;

/** El análisis no se puede ejecutar por falta de datos o parámetros inválidos (HTTP 400). */
public class AnalisisException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public AnalisisException(String mensaje) {
        super(mensaje);
    }
}
