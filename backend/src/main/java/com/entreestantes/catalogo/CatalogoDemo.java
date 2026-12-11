package com.entreestantes.catalogo;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration
@Profile("demo")
class CatalogoDemo {
    @Bean
    ApplicationRunner crearCatalogoDemo(JdbcTemplate jdbc, TransactionTemplate transaccion) {
        return args -> transaccion.executeWithoutResult(estado -> {
            jdbc.execute("LOCK TABLE libro IN EXCLUSIVE MODE");
            Long cantidad = jdbc.queryForObject("SELECT COUNT(*) FROM libro", Long.class);
            if (cantidad != null && cantidad > 0) {
                return;
            }
            agregar(jdbc, "La casa de los espíritus", "Isabel Allende", "Novela",
                    "Una familia atraviesa varias generaciones de amores, conflictos y cambios.", 2);
            agregar(jdbc, "El principito", "Antoine de Saint-Exupéry", "Fantasía",
                    "Un piloto conoce a un pequeño viajero y descubre otra forma de mirar el mundo.", 1);
            agregar(jdbc, "Veinte poemas de amor", "Pablo Neruda", "Poesía",
                    "Poemas sobre el amor y la pérdida, el mar y la memoria.", 1);
            agregar(jdbc, "El infinito en un junco", "Irene Vallejo", "Ensayo",
                    "Un recorrido por la historia de los libros y de quienes conservaron las palabras.", 2);
            agregar(jdbc, "Pedro Páramo", "Juan Rulfo", "Novela",
                    "Juan Preciado llega a Comala en busca de su padre.", 0);
            agregar(jdbc, "Las ciudades invisibles", "Italo Calvino", "Fantasía",
                    "Marco Polo describe ciudades imaginarias de la memoria y el deseo.", 2);
        });
    }

    private void agregar(JdbcTemplate jdbc, String titulo, String autor, String genero, String sinopsis, int disponibles) {
        Long id = jdbc.queryForObject(
                "INSERT INTO libro(titulo, autor, genero, sinopsis) VALUES (?, ?, ?, ?) RETURNING id",
                Long.class, titulo, autor, genero, sinopsis);
        for (int numero = 1; numero <= disponibles; numero++) {
            jdbc.update("INSERT INTO ejemplar(libro_id, codigo, estado) VALUES (?, ?, 'DISPONIBLE')",
                    id, "DEMO-" + id + "-" + numero);
        }
    }
}
