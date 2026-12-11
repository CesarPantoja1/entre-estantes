package com.entreestantes.catalogo;

import java.util.List;

public record CatalogoPagina(List<LibroConsulta> libros, int pagina, int tamano, long total) {
}
