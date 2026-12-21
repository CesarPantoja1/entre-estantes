package com.entreestantes.catalogo.entidad;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "foto_ejemplar")
public class FotoEjemplar {
    @Id
    @Column(name = "ejemplar_id")
    private Long ejemplarId;

    @Column(nullable = false, length = 20)
    private String tipo;

    @Column(nullable = false, columnDefinition = "bytea")
    private byte[] contenido;

    protected FotoEjemplar() {}

    public FotoEjemplar(long ejemplarId, String tipo, byte[] contenido) {
        this.ejemplarId = ejemplarId;
        actualizar(tipo, contenido);
    }

    public void actualizar(String tipo, byte[] contenido) {
        this.tipo = tipo;
        this.contenido = contenido.clone();
    }

    public String getTipo() { return tipo; }
    public byte[] getContenido() { return contenido.clone(); }
}
