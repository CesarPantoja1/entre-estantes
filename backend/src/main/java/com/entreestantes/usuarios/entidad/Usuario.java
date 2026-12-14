package com.entreestantes.usuarios.entidad;

import com.entreestantes.usuarios.entidad.Rol;

import java.util.Locale;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "usuario")
public class Usuario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nombre;

    @Column(nullable = false, length = 254, unique = true)
    private String correo;

    @Column(name = "contrasena_hash", nullable = false, length = 255)
    private String contrasenaHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Rol rol;

    @Column(nullable = false)
    private boolean activo = true;

    protected Usuario() {
    }

    public Usuario(String nombre, String correo, String contrasenaHash, Rol rol) {
        this.nombre = Objects.requireNonNull(nombre).trim();
        this.correo = Objects.requireNonNull(correo).trim().toLowerCase(Locale.ROOT);
        this.contrasenaHash = Objects.requireNonNull(contrasenaHash);
        this.rol = Objects.requireNonNull(rol);
        if (this.nombre.isEmpty() || this.correo.isEmpty() || this.contrasenaHash.isBlank()) {
            throw new IllegalArgumentException("El nombre, el correo y el hash de contraseña son obligatorios.");
        }
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getCorreo() { return correo; }
    public String getContrasenaHash() { return contrasenaHash; }
    public Rol getRol() { return rol; }
    public boolean isActivo() { return activo; }
}
