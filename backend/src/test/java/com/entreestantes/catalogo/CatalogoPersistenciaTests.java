package com.entreestantes.catalogo;

import com.entreestantes.catalogo.entidad.Libro;
import com.entreestantes.catalogo.entidad.Ejemplar;
import com.entreestantes.catalogo.entidad.EstadoEjemplar;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class CatalogoPersistenciaTests {
    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    @Transactional
    void guardaUnLibroConEjemplaresDeDistintosEstados() {
        Libro libro = new Libro("Un libro", "Una autora", "Novela", "Una historia.");
        entityManager.persist(libro);
        entityManager.persist(new Ejemplar(libro, "TEST-001", EstadoEjemplar.DISPONIBLE));
        entityManager.persist(new Ejemplar(libro, "TEST-002", EstadoEjemplar.PRESTADO));
        entityManager.flush();
        entityManager.clear();

        assertThat(entityManager.find(Libro.class, libro.getId()).getTitulo()).isEqualTo("Un libro");
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM ejemplar WHERE libro_id = ? AND estado = 'DISPONIBLE'",
                Long.class, libro.getId())).isEqualTo(1);
    }

    @Test
    @Transactional
    void rechazaUnEjemplarQueNoPerteneceAUnLibroExistente() {
        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO ejemplar (libro_id, codigo, estado) VALUES (?, ?, ?)",
                -1, "TEST-ORFANO", "DISPONIBLE"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
