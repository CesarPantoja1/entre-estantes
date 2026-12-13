package com.entreestantes.catalogo.dto;

import com.entreestantes.catalogo.dto.LibroConsulta;

import java.util.List;

public record CatalogoPagina(List<LibroConsulta> libros, int pagina, int tamano, long total) {
}
