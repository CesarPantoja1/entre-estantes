package com.entreestantes.catalogo;

public record LibroConsulta(
        long id,
        String titulo,
        String autor,
        String genero,
        String sinopsis,
        long ejemplaresDisponibles) {
}
