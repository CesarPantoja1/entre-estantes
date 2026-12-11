package com.entreestantes.catalogo;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CatalogoRepositorio {
    private static final String SELECCION = """
            SELECT l.id, l.titulo, l.autor, l.genero, l.sinopsis,
                   COUNT(e.id) FILTER (WHERE e.estado = 'DISPONIBLE') AS disponibles
            FROM libro l LEFT JOIN ejemplar e ON e.libro_id = l.id
            """;
    private static final String FILTROS = """
            WHERE (:buscar = '' OR LOWER(l.titulo) LIKE :patron ESCAPE '!'
                OR LOWER(l.autor) LIKE :patron ESCAPE '!')
              AND (:genero = '' OR LOWER(l.genero) = LOWER(:genero))
              AND (NOT :solo_disponibles OR EXISTS (
                  SELECT 1 FROM ejemplar disponible
                  WHERE disponible.libro_id = l.id AND disponible.estado = 'DISPONIBLE'
              ))
            """;
    private static final RowMapper<LibroConsulta> MAPEO = (fila, indice) -> new LibroConsulta(
            fila.getLong("id"), fila.getString("titulo"), fila.getString("autor"),
            fila.getString("genero"), fila.getString("sinopsis"), fila.getLong("disponibles"));

    private final NamedParameterJdbcTemplate jdbc;

    public CatalogoRepositorio(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public CatalogoPagina buscar(String buscar, String genero, boolean soloDisponibles, int pagina, int tamano) {
        String texto = buscar.trim().toLowerCase(java.util.Locale.ROOT);
        String patron = "%" + texto.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        MapSqlParameterSource parametros = new MapSqlParameterSource()
                .addValue("buscar", texto)
                .addValue("patron", patron)
                .addValue("genero", genero.trim())
                .addValue("solo_disponibles", soloDisponibles)
                .addValue("limite", tamano)
                .addValue("desplazamiento", (long) pagina * tamano);

        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM libro l " + FILTROS, parametros, Long.class);
        List<LibroConsulta> libros = jdbc.query(SELECCION + FILTROS + """
                GROUP BY l.id
                ORDER BY LOWER(l.titulo), l.id
                LIMIT :limite OFFSET :desplazamiento
                """, parametros, MAPEO);
        return new CatalogoPagina(libros, pagina, tamano, total == null ? 0 : total);
    }

    public Optional<LibroConsulta> obtener(long id) {
        List<LibroConsulta> libros = jdbc.query(SELECCION + """
                WHERE l.id = :id
                GROUP BY l.id
                """, Map.of("id", id), MAPEO);
        return libros.stream().findFirst();
    }
}
