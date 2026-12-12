package com.entreestantes.catalogo;

import java.util.Locale;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

@Repository
public class CatalogoRepositorio {
    private final LibroRepositorio libros;

    public CatalogoRepositorio(LibroRepositorio libros) {
        this.libros = libros;
    }

    public CatalogoPagina buscar(String buscar, String genero, boolean soloDisponibles, int pagina, int tamano) {
        String texto = buscar.trim().toLowerCase(Locale.ROOT);
        String patron = "%" + texto.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        Page<LibroConsulta> resultado = libros.buscar(texto, patron, genero.trim(), soloDisponibles,
                PageRequest.of(pagina, tamano));
        return new CatalogoPagina(resultado.getContent(), pagina, tamano, resultado.getTotalElements());
    }

    public Optional<LibroConsulta> obtener(long id) {
        return libros.consultarPorId(id);
    }
}
