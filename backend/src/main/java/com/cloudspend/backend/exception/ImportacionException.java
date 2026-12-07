package com.cloudspend.backend.exception;

/** Error que invalida el archivo completo (vacío, sin columnas obligatorias, mal formado). */
public class ImportacionException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ImportacionException(String mensaje) {
        super(mensaje);
    }
}
