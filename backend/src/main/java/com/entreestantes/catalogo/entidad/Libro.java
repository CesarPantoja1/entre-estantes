package com.entreestantes.catalogo.entidad;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "libro")
public class Libro {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Column(nullable = false, length = 200)
    private String autor;

    @Column(nullable = false, length = 100)
    private String genero;

    @Column(nullable = false, columnDefinition = "text")
    private String sinopsis;

    protected Libro() {
    }

    public Libro(String titulo, String autor, String genero, String sinopsis) {
        actualizar(titulo, autor, genero, sinopsis);
    }

    public void actualizar(String titulo, String autor, String genero, String sinopsis) {
        this.titulo = titulo;
        this.autor = autor;
        this.genero = genero;
        this.sinopsis = sinopsis;
    }

    public Long getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getAutor() { return autor; }
    public String getGenero() { return genero; }
    public String getSinopsis() { return sinopsis; }
}
