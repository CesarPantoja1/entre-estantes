package com.entreestantes.catalogo.dto;

import java.util.List;

public record PaginaEjemplares(List<EjemplarGestion> ejemplares, int pagina, int tamano, long total) {}
