package com.cloudspend.backend.dto;

import com.cloudspend.backend.enums.CategoriaServicio;

public record ServicioDto(Integer id, String codigo, String nombre,
                          CategoriaServicio categoria, boolean mideUtilizacion) {
}
