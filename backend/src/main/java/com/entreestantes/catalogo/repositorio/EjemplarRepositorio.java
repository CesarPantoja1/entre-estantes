package com.entreestantes.catalogo.repositorio;

import com.entreestantes.catalogo.entidad.Ejemplar;

import org.springframework.data.jpa.repository.JpaRepository;

public interface EjemplarRepositorio extends JpaRepository<Ejemplar, Long> {
}
