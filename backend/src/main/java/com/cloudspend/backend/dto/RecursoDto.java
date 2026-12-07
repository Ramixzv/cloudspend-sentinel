package com.cloudspend.backend.dto;

/** Recurso cloud para llenar filtros y listas. */
public record RecursoDto(Long id, Integer servicioId, String servicio, String identificador, String nombre, String tipoInstancia, String region, String entorno, boolean activo) {
}
