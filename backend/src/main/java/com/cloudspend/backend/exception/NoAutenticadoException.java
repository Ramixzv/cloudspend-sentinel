package com.cloudspend.backend.exception;

/** No hay una sesión válida (HTTP 401). */
public class NoAutenticadoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public NoAutenticadoException(String mensaje) {
        super(mensaje);
    }
}
