package com.cloudspend.backend.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ManejadorErrores {

    @ExceptionHandler(ImportacionException.class)
    public ResponseEntity<ProblemDetail> archivoNoValido(ImportacionException ex) {
        return respuesta(400, "Archivo no válido", ex.getMessage());
    }

    @ExceptionHandler(AnalisisException.class)
    public ResponseEntity<ProblemDetail> analisisNoPosible(AnalisisException ex) {
        return respuesta(400, "No se puede ejecutar el análisis", ex.getMessage());
    }

    @ExceptionHandler(SolicitudInvalidaException.class)
    public ResponseEntity<ProblemDetail> solicitudInvalida(SolicitudInvalidaException ex) {
        return respuesta(400, "Solicitud inválida", ex.getMessage());
    }

    @ExceptionHandler(NoEncontradoException.class)
    public ResponseEntity<ProblemDetail> noEncontrado(NoEncontradoException ex) {
        return respuesta(404, "No encontrado", ex.getMessage());
    }

    @ExceptionHandler(NoAutenticadoException.class)
    public ResponseEntity<ProblemDetail> noAutenticado(NoAutenticadoException ex) {
        return respuesta(401, "Sesión requerida", ex.getMessage());
    }

    @ExceptionHandler(MotorAnaliticoException.class)
    public ResponseEntity<ProblemDetail> motorAnalitico(MotorAnaliticoException ex) {
        return respuesta(ex.getEstado(), "Motor analítico", ex.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> conflicto(DataIntegrityViolationException ex) {
        return respuesta(409, "Conflicto",
                "La operación viola una restricción de la base de datos (por ejemplo, ya existe una "
                        + "recomendación pendiente del mismo tipo para ese recurso).");
    }

    private ResponseEntity<ProblemDetail> respuesta(int estado, String titulo, String detalle) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(estado), detalle);
        problema.setTitle(titulo);
        return ResponseEntity.status(estado).body(problema);
    }
}
