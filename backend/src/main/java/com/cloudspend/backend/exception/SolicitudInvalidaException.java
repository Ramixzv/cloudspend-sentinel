package com.cloudspend.backend.exception;

/** Parámetros de consulta inválidos o inconsistentes (HTTP 400). */
public class SolicitudInvalidaException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public SolicitudInvalidaException(String mensaje) {
        super(mensaje);
    }
}
