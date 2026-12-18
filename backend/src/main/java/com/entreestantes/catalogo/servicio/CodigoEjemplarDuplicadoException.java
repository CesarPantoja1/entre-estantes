package com.entreestantes.catalogo.servicio;

public class CodigoEjemplarDuplicadoException extends RuntimeException {
    public CodigoEjemplarDuplicadoException(Throwable causa) { super("El código del ejemplar ya existe.", causa); }
}
