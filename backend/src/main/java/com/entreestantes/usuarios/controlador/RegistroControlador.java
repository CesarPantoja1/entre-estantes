package com.entreestantes.usuarios.controlador;

import com.entreestantes.usuarios.entidad.Usuario;
import com.entreestantes.usuarios.entidad.Rol;
import com.entreestantes.usuarios.repositorio.UsuarioRepositorio;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Pattern;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
class RegistroControlador {
    private static final Pattern CORREO = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private final UsuarioRepositorio usuarios;
    private final PasswordEncoder encoder;

    RegistroControlador(UsuarioRepositorio usuarios, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.encoder = encoder;
    }

    record SolicitudRegistro(String nombre, String correo, String contrasena) {}

    @PostMapping("/api/registro")
    @ResponseStatus(HttpStatus.CREATED)
    void registrar(@RequestBody SolicitudRegistro solicitud) {
        if (solicitud.nombre() == null || solicitud.correo() == null || solicitud.contrasena() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Datos incompletos.");
        }
        String nombre = solicitud.nombre().trim();
        String correo = solicitud.correo().trim().toLowerCase(Locale.ROOT);
        String clave = solicitud.contrasena();
        int bytes = clave.getBytes(StandardCharsets.UTF_8).length;
        if (nombre.isEmpty() || nombre.length() > 150 || correo.length() > 254
                || !CORREO.matcher(correo).matches() || clave.length() < 10 || bytes > 72 || clave.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Datos de registro inválidos.");
        }
        try {
            usuarios.saveAndFlush(new Usuario(nombre, correo, encoder.encode(clave), Rol.LECTOR));
        } catch (DataIntegrityViolationException ex) {
            if (usuarios.findByCorreo(correo).isPresent()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "No se pudo crear la cuenta.");
            }
            throw ex;
        }
    }
}
