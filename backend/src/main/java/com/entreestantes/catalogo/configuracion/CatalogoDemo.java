package com.entreestantes.catalogo.configuracion;

import com.entreestantes.catalogo.entidad.Libro;
import com.entreestantes.catalogo.entidad.Ejemplar;
import com.entreestantes.catalogo.entidad.EstadoEjemplar;
import com.entreestantes.catalogo.repositorio.LibroRepositorio;
import com.entreestantes.catalogo.repositorio.EjemplarRepositorio;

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
    ApplicationRunner crearCatalogoDemo(JdbcTemplate jdbc, TransactionTemplate transaccion,
            LibroRepositorio libros, EjemplarRepositorio ejemplares) {
        return args -> transaccion.executeWithoutResult(estado -> {
            // PostgreSQL serializa la carga inicial entre instancias; JPA no expone este bloqueo de tabla.
            jdbc.execute("LOCK TABLE libro IN EXCLUSIVE MODE");
            if (libros.count() > 0) {
                return;
            }
            agregar(libros, ejemplares, "La casa de los espíritus", "Isabel Allende", "Novela",
                    "Una familia atraviesa varias generaciones de amores, conflictos y cambios.", 2);
            agregar(libros, ejemplares, "El principito", "Antoine de Saint-Exupéry", "Fantasía",
                    "Un piloto conoce a un pequeño viajero y descubre otra forma de mirar el mundo.", 1);
            agregar(libros, ejemplares, "Veinte poemas de amor", "Pablo Neruda", "Poesía",
                    "Poemas sobre el amor y la pérdida, el mar y la memoria.", 1);
            agregar(libros, ejemplares, "El infinito en un junco", "Irene Vallejo", "Ensayo",
                    "Un recorrido por la historia de los libros y de quienes conservaron las palabras.", 2);
            agregar(libros, ejemplares, "Pedro Páramo", "Juan Rulfo", "Novela",
                    "Juan Preciado llega a Comala en busca de su padre.", 0);
            agregar(libros, ejemplares, "Las ciudades invisibles", "Italo Calvino", "Fantasía",
                    "Marco Polo describe ciudades imaginarias de la memoria y el deseo.", 2);
        });
    }

    private void agregar(LibroRepositorio libros, EjemplarRepositorio ejemplares, String titulo,
            String autor, String genero, String sinopsis, int disponibles) {
        Libro libro = libros.save(new Libro(titulo, autor, genero, sinopsis));
        for (int numero = 1; numero <= disponibles; numero++) {
            ejemplares.save(new Ejemplar(libro, "DEMO-" + libro.getId() + "-" + numero,
                    EstadoEjemplar.DISPONIBLE));
        }
    }
}
