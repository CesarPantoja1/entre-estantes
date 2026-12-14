package com.entreestantes.usuarios.servicio;

public class CorreoRegistradoException extends RuntimeException {
    public CorreoRegistradoException() {
        super("No se pudo crear la cuenta.");
    }
}
