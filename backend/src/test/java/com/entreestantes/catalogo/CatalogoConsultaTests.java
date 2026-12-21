package com.entreestantes.catalogo;

import com.entreestantes.catalogo.dto.CatalogoPagina;
import com.entreestantes.catalogo.servicio.CatalogoServicio;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class CatalogoConsultaTests {
    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private CatalogoServicio catalogo;

    @Test
    void filtraYPaginaSinPerderTitulosAgotados() {
        long primero = insertarLibro("Alas de papel", "Luna Pérez", "Novela");
        long segundo = insertarLibro("Bosque de papel", "Luna Pérez", "Novela");
        insertarLibro("Cielo", "Otra autora", "Poesía");
        jdbc.update("INSERT INTO ejemplar(libro_id, codigo, estado) VALUES (?, ?, ?)",
                primero, "CONSULTA-001", "DISPONIBLE");
        jdbc.update("INSERT INTO ejemplar(libro_id, codigo, estado) VALUES (?, ?, ?)",
                primero, "CONSULTA-002", "PRESTADO");
        jdbc.update("INSERT INTO ejemplar(libro_id, codigo, estado) VALUES (?, ?, ?)",
                segundo, "CONSULTA-003", "RETIRADO");

        CatalogoPagina primeraPagina = catalogo.buscar("PÉREZ", "novela", false, 0, 1);
        assertThat(primeraPagina.total()).isEqualTo(2);
        assertThat(primeraPagina.libros()).singleElement()
                .satisfies(libro -> assertThat(libro.ejemplaresDisponibles()).isEqualTo(1));
        assertThat(catalogo.buscar("papel", "", false, 1, 1).libros()).singleElement()
                .satisfies(libro -> assertThat(libro.ejemplaresDisponibles()).isZero());
        assertThat(catalogo.buscar("papel", "", true, 0, 12).total()).isEqualTo(1);
        assertThat(catalogo.buscar("%", "", false, 0, 12).total()).isZero();
        assertThat(catalogo.obtener(segundo)).get()
                .satisfies(libro -> assertThat(libro.ejemplaresDisponibles()).isZero());
        assertThat(catalogo.obtener(-1)).isEmpty();
    }

    @Test
    void incluyeLibrosSinEjemplaresYBuscaCaracteresLiterales() {
        long sinEjemplares = insertarLibro("Historia 100% real", "Autora", "Ensayo");
        insertarLibro("Historia 1000 real", "Autor", "Ensayo");
        insertarLibro("Título_con_guion", "Autor", "Ensayo");

        assertThat(catalogo.buscar("100%", "", false, 0, 12).libros())
                .singleElement().satisfies(libro -> {
                    assertThat(libro.id()).isEqualTo(sinEjemplares);
                    assertThat(libro.ejemplaresDisponibles()).isZero();
                });
        assertThat(catalogo.buscar("_", "", false, 0, 12).total()).isEqualTo(1);
        assertThat(catalogo.buscar("100%", "", true, 0, 12).total()).isZero();
        assertThat(catalogo.obtener(sinEjemplares)).get()
                .satisfies(libro -> assertThat(libro.ejemplaresDisponibles()).isZero());
    }

    private long insertarLibro(String titulo, String autor, String genero) {
        Long id = jdbc.queryForObject(
                "INSERT INTO libro(titulo, autor, genero, sinopsis) VALUES (?, ?, ?, '') RETURNING id",
                Long.class, titulo, autor, genero);
        return java.util.Objects.requireNonNull(id);
    }
}
