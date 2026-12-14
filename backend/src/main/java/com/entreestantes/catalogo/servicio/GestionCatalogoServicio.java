package com.entreestantes.catalogo.servicio;

import java.util.Optional;

import com.entreestantes.catalogo.dto.DatosLibro;
import com.entreestantes.catalogo.dto.LibroGestion;
import com.entreestantes.catalogo.entidad.Libro;
import com.entreestantes.catalogo.repositorio.LibroRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GestionCatalogoServicio {
    private final LibroRepositorio libros;

    public GestionCatalogoServicio(LibroRepositorio libros) {
        this.libros = libros;
    }

    @Transactional
    public LibroGestion crear(DatosLibro datos) {
        DatosLibro valido = validar(datos);
        Libro libro = libros.save(new Libro(valido.titulo(), valido.autor(), valido.genero(), valido.sinopsis()));
        return convertir(libro);
    }

    @Transactional
    public Optional<LibroGestion> actualizar(long id, DatosLibro datos) {
        DatosLibro valido = validar(datos);
        return libros.findById(id).map(libro -> {
            libro.actualizar(valido.titulo(), valido.autor(), valido.genero(), valido.sinopsis());
            return convertir(libro);
        });
    }

    private DatosLibro validar(DatosLibro datos) {
        if (datos == null || datos.titulo() == null || datos.autor() == null
                || datos.genero() == null || datos.sinopsis() == null) {
            throw new IllegalArgumentException("Todos los campos son obligatorios.");
        }
        String titulo = datos.titulo().trim();
        String autor = datos.autor().trim();
        String genero = datos.genero().trim();
        String sinopsis = datos.sinopsis().trim();
        if (titulo.isEmpty() || titulo.length() > 200 || autor.isEmpty() || autor.length() > 200
                || genero.isEmpty() || genero.length() > 100 || sinopsis.length() > 10000) {
            throw new IllegalArgumentException("Los datos del libro no son válidos.");
        }
        return new DatosLibro(titulo, autor, genero, sinopsis);
    }

    private LibroGestion convertir(Libro libro) {
        return new LibroGestion(libro.getId(), libro.getTitulo(), libro.getAutor(), libro.getGenero(), libro.getSinopsis());
    }
}
