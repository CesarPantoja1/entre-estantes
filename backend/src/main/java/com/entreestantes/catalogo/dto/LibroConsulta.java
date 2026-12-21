package com.entreestantes.catalogo.dto;

public record LibroConsulta(
        long id,
        String titulo,
        String autor,
        String genero,
        String sinopsis,
        long ejemplaresDisponibles) {
}
