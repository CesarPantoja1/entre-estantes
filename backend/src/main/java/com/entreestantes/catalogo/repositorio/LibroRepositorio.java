package com.entreestantes.catalogo.repositorio;

import com.entreestantes.catalogo.entidad.Libro;
import com.entreestantes.catalogo.entidad.Ejemplar;
import com.entreestantes.catalogo.entidad.EstadoEjemplar;
import com.entreestantes.catalogo.dto.LibroConsulta;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LibroRepositorio extends JpaRepository<Libro, Long> {
    String FILTROS = """
            WHERE (:buscar = '' OR LOWER(l.titulo) LIKE :patron ESCAPE '!'
                OR LOWER(l.autor) LIKE :patron ESCAPE '!')
              AND (:genero = '' OR LOWER(l.genero) = LOWER(:genero))
              AND (:soloDisponibles = false OR EXISTS (
                  SELECT d.id FROM Ejemplar d
                  WHERE d.libro = l AND d.estado = com.entreestantes.catalogo.entidad.EstadoEjemplar.DISPONIBLE
              ))
            """;
    String PROYECCION = """
            SELECT new com.entreestantes.catalogo.dto.LibroConsulta(
                l.id, l.titulo, l.autor, l.genero, l.sinopsis,
                COUNT(e.id))
            FROM Libro l LEFT JOIN Ejemplar e
                ON e.libro = l AND e.estado = com.entreestantes.catalogo.entidad.EstadoEjemplar.DISPONIBLE
            """;
    String AGRUPAR = " GROUP BY l.id, l.titulo, l.autor, l.genero, l.sinopsis ";

    @Query(value = PROYECCION + FILTROS + AGRUPAR + " ORDER BY LOWER(l.titulo), l.id",
           countQuery = "SELECT COUNT(l) FROM Libro l " + FILTROS)
    Page<LibroConsulta> buscar(@Param("buscar") String buscar, @Param("patron") String patron,
            @Param("genero") String genero, @Param("soloDisponibles") boolean soloDisponibles,
            Pageable pagina);

    @Query(PROYECCION + " WHERE l.id = :id " + AGRUPAR)
    Optional<LibroConsulta> consultarPorId(@Param("id") long id);
}
