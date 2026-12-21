package com.entreestantes.catalogo.controlador;

import java.net.URI;

import com.entreestantes.catalogo.dto.DatosEjemplar;
import com.entreestantes.catalogo.dto.EjemplarGestion;
import com.entreestantes.catalogo.dto.PaginaEjemplares;
import com.entreestantes.catalogo.servicio.CodigoEjemplarDuplicadoException;
import com.entreestantes.catalogo.servicio.GestionEjemplaresServicio;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/gestion")
class GestionEjemplaresControlador {
    private final GestionEjemplaresServicio servicio;

    GestionEjemplaresControlador(GestionEjemplaresServicio servicio) { this.servicio = servicio; }

    @GetMapping("/libros/{libroId}/ejemplares")
    PaginaEjemplares listar(@PathVariable long libroId,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamano) {
        if (pagina < 0 || tamano < 1 || tamano > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La paginación no es válida.");
        }
        return servicio.listar(libroId, pagina, tamano)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Libro no encontrado."));
    }

    @GetMapping("/ejemplares/{id}")
    EjemplarGestion obtener(@PathVariable long id) {
        return servicio.obtener(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ejemplar no encontrado."));
    }

    @PostMapping("/libros/{libroId}/ejemplares")
    ResponseEntity<EjemplarGestion> registrar(@PathVariable long libroId, @RequestBody DatosEjemplar datos) {
        try {
            EjemplarGestion ejemplar = servicio.registrar(libroId, datos.codigo())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Libro no encontrado."));
            return ResponseEntity.created(URI.create("/api/gestion/ejemplares/" + ejemplar.id())).body(ejemplar);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage(), ex);
        } catch (CodigoEjemplarDuplicadoException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ex.getMessage(), ex);
        }
    }

    @PostMapping("/ejemplares/{id}/retiro")
    EjemplarGestion retirar(@PathVariable long id) {
        try {
            return servicio.retirar(id)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ejemplar no encontrado."));
        } catch (IllegalStateException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ex.getMessage(), ex);
        }
    }
}
