package com.entreestantes.catalogo.repositorio;

import com.entreestantes.catalogo.entidad.Ejemplar;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;

public interface EjemplarRepositorio extends JpaRepository<Ejemplar, Long> {
    Page<Ejemplar> findByLibroIdOrderByIdAsc(long libroId, Pageable pagina);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Ejemplar e where e.id = :id")
    Optional<Ejemplar> buscarParaActualizar(@Param("id") long id);
}
