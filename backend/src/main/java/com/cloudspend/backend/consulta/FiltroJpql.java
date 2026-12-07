package com.cloudspend.backend.consulta;

import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.persistence.Query;

/**
 * Arma condiciones JPQL solo para los filtros que realmente se enviaron. Así nunca se pasa un parámetro
 * null a la base de datos (que con PostgreSQL y Hibernate puede fallar con "could not determine data type").
 */
public final class FiltroJpql {

    private final StringBuilder condiciones = new StringBuilder();
    private final Map<String, Object> parametros = new LinkedHashMap<>();

    /** Agrega "and condicion" solo si el valor no es null. */
    public FiltroJpql y(String condicion, String parametro, Object valor) {
        if (valor != null) {
            condiciones.append(" and ").append(condicion);
            parametros.put(parametro, valor);
        }
        return this;
    }

    /** Como {@link #y}, pero el valor es OBLIGATORIO: si es null falla en vez de omitir el filtro (p. ej. el usuario). */
    public FiltroJpql obligatorio(String condicion, String parametro, Object valor) {
        if (valor == null) {
            throw new IllegalStateException("El filtro obligatorio '" + parametro + "' no puede ser null");
        }
        condiciones.append(" and ").append(condicion);
        parametros.put(parametro, valor);
        return this;
    }

    /** Texto para pegar después de "where 1=1". */
    public String condiciones() {
        return condiciones.toString();
    }

    public Map<String, Object> parametros() {
        return parametros;
    }

    public void aplicar(Query consulta) {
        parametros.forEach(consulta::setParameter);
    }
}
