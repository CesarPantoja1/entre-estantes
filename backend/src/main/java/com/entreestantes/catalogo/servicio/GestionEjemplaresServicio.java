package com.entreestantes.catalogo.servicio;

import java.util.Optional;

import com.entreestantes.catalogo.dto.EjemplarGestion;
import com.entreestantes.catalogo.dto.PaginaEjemplares;
import com.entreestantes.catalogo.entidad.Ejemplar;
import com.entreestantes.catalogo.entidad.EstadoEjemplar;
import com.entreestantes.catalogo.repositorio.EjemplarRepositorio;
import com.entreestantes.catalogo.repositorio.LibroRepositorio;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GestionEjemplaresServicio {
    private final LibroRepositorio libros;
    private final EjemplarRepositorio ejemplares;

    public GestionEjemplaresServicio(LibroRepositorio libros, EjemplarRepositorio ejemplares) {
        this.libros = libros;
        this.ejemplares = ejemplares;
    }

    @Transactional
    public Optional<EjemplarGestion> registrar(long libroId, String codigo) {
        if (codigo == null || codigo.isBlank() || codigo.trim().length() > 50) {
            throw new IllegalArgumentException("El código debe contener entre 1 y 50 caracteres.");
        }
        return libros.findById(libroId).map(libro -> {
            try {
                return convertir(ejemplares.saveAndFlush(new Ejemplar(libro, codigo.trim(), EstadoEjemplar.DISPONIBLE)));
            } catch (DataIntegrityViolationException ex) {
                if ("23505".equals(sqlState(ex))) throw new CodigoEjemplarDuplicadoException(ex);
                throw ex;
            }
        });
    }

    @Transactional
    public Optional<EjemplarGestion> retirar(long id) {
        return ejemplares.buscarParaActualizar(id).map(ejemplar -> {
            ejemplar.retirar();
            return convertir(ejemplar);
        });
    }

    @Transactional(readOnly = true)
    public Optional<EjemplarGestion> obtener(long id) {
        return ejemplares.findById(id).map(this::convertir);
    }

    @Transactional(readOnly = true)
    public Optional<PaginaEjemplares> listar(long libroId, int pagina, int tamano) {
        if (!libros.existsById(libroId)) return Optional.empty();
        var resultado = ejemplares.findByLibroIdOrderByIdAsc(libroId, PageRequest.of(pagina, tamano));
        return Optional.of(new PaginaEjemplares(resultado.map(this::convertir).getContent(),
                pagina, tamano, resultado.getTotalElements()));
    }

    private String sqlState(Throwable ex) {
        for (Throwable causa = ex; causa != null; causa = causa.getCause()) {
            if (causa instanceof java.sql.SQLException sql) return sql.getSQLState();
        }
        return null;
    }

    private EjemplarGestion convertir(Ejemplar ejemplar) {
        return new EjemplarGestion(ejemplar.getId(), ejemplar.getLibro().getId(), ejemplar.getCodigo(), ejemplar.getEstado().name());
    }
}
