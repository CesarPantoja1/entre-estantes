package com.entreestantes.catalogo.entidad;

import com.entreestantes.catalogo.entidad.Libro;
import com.entreestantes.catalogo.entidad.EstadoEjemplar;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "ejemplar")
public class Ejemplar {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "libro_id", nullable = false)
    private Libro libro;

    @Column(nullable = false, unique = true, length = 50)
    private String codigo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoEjemplar estado;

    protected Ejemplar() {
    }

    public Ejemplar(Libro libro, String codigo, EstadoEjemplar estado) {
        this.libro = libro;
        this.codigo = codigo;
        this.estado = estado;
    }

    public Long getId() { return id; }
    public Libro getLibro() { return libro; }
    public String getCodigo() { return codigo; }
    public EstadoEjemplar getEstado() { return estado; }

    public void retirar() {
        if (estado != EstadoEjemplar.DISPONIBLE && estado != EstadoEjemplar.EN_MANTENIMIENTO) {
            throw new IllegalStateException("El ejemplar no puede retirarse en su estado actual.");
        }
        estado = EstadoEjemplar.RETIRADO;
    }
}
