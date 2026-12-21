package com.entreestantes.catalogo.controlador;

import java.net.URI;

import com.entreestantes.catalogo.dto.DatosLibro;
import com.entreestantes.catalogo.dto.LibroGestion;
import com.entreestantes.catalogo.servicio.GestionCatalogoServicio;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/gestion/libros")
class GestionCatalogoControlador {
    private final GestionCatalogoServicio catalogo;

    GestionCatalogoControlador(GestionCatalogoServicio catalogo) {
        this.catalogo = catalogo;
    }

    @PostMapping
    ResponseEntity<LibroGestion> crear(@RequestBody DatosLibro datos) {
        try {
            LibroGestion libro = catalogo.crear(datos);
            return ResponseEntity.created(URI.create("/api/libros/" + libro.id())).body(libro);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage(), ex);
        }
    }

    @PutMapping("/{id}")
    LibroGestion actualizar(@PathVariable long id, @RequestBody DatosLibro datos) {
        try {
            return catalogo.actualizar(id, datos)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Libro no encontrado."));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage(), ex);
        }
    }
}
