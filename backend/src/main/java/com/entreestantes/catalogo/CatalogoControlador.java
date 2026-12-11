package com.entreestantes.catalogo;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/libros")
public class CatalogoControlador {
    private final CatalogoRepositorio catalogo;

    public CatalogoControlador(CatalogoRepositorio catalogo) {
        this.catalogo = catalogo;
    }

    @GetMapping
    public CatalogoPagina listar(
            @RequestParam(defaultValue = "") String buscar,
            @RequestParam(defaultValue = "") String genero,
            @RequestParam(defaultValue = "false") boolean soloDisponibles,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "12") int tamano) {
        if (pagina < 0 || tamano < 1 || tamano > 100 || buscar.length() > 200 || genero.length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los filtros o la paginación no son válidos.");
        }
        return catalogo.buscar(buscar, genero, soloDisponibles, pagina, tamano);
    }

    @GetMapping("/{id}")
    public LibroConsulta detalle(@PathVariable long id) {
        return catalogo.obtener(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Libro no encontrado."));
    }
}
