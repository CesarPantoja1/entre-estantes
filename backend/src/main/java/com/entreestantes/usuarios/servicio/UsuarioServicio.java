package com.entreestantes.usuarios.servicio;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

import com.entreestantes.usuarios.dto.SesionActual;
import com.entreestantes.usuarios.entidad.Rol;
import com.entreestantes.usuarios.entidad.Usuario;
import com.entreestantes.usuarios.repositorio.UsuarioRepositorio;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UsuarioServicio {
    private static final Pattern CORREO = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private final UsuarioRepositorio usuarios;
    private final PasswordEncoder encoder;

    public UsuarioServicio(UsuarioRepositorio usuarios, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.encoder = encoder;
    }

    public void registrarLector(String nombreEntrada, String correoEntrada, String clave) {
        if (nombreEntrada == null || correoEntrada == null || clave == null) {
            throw new IllegalArgumentException("Datos incompletos.");
        }
        String nombre = nombreEntrada.trim();
        String correo = correoEntrada.trim().toLowerCase(Locale.ROOT);
        int bytes = clave.getBytes(StandardCharsets.UTF_8).length;
        if (nombre.isEmpty() || nombre.length() > 150 || correo.length() > 254
                || !CORREO.matcher(correo).matches() || clave.length() < 10 || bytes > 72 || clave.isBlank()) {
            throw new IllegalArgumentException("Datos de registro inválidos.");
        }
        try {
            usuarios.saveAndFlush(new Usuario(nombre, correo, encoder.encode(clave), Rol.LECTOR));
        } catch (DataIntegrityViolationException ex) {
            if (usuarios.findByCorreo(correo).isPresent()) throw new CorreoRegistradoException();
            throw ex;
        }
    }

    public Optional<SesionActual> buscarCuentaActiva(String correo) {
        return usuarios.findByCorreo(correo).filter(Usuario::isActivo)
                .map(usuario -> new SesionActual(usuario.getNombre(), usuario.getCorreo(), usuario.getRol().name()));
    }
}
