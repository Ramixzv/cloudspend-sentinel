package com.cloudspend.backend.exception;

/** Falla al comunicarse con el motor analítico de Python: 503 si no responde, 502 si responde mal. */
public class MotorAnaliticoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int estado;

    public MotorAnaliticoException(int estado, String mensaje) {
        super(mensaje);
        this.estado = estado;
    }

    public int getEstado() {
        return estado;
    }
}
