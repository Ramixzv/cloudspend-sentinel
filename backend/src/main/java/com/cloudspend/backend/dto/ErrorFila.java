package com.cloudspend.backend.dto;

/** Una fila rechazada del CSV, con su número de línea y el motivo. */
public record ErrorFila(int linea, String mensaje) {
}
