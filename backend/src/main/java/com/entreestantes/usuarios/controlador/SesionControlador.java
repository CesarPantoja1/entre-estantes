package com.entreestantes.usuarios.controlador;

import com.entreestantes.usuarios.entidad.Usuario;
import com.entreestantes.usuarios.repositorio.UsuarioRepositorio;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
class SesionControlador {
    private final UsuarioRepositorio usuarios;

    SesionControlador(UsuarioRepositorio usuarios) {
        this.usuarios = usuarios;
    }

    record TokenCsrf(String token, String encabezado) {}
    record SesionActual(String nombre, String correo, String rol) {}

    @GetMapping("/api/csrf")
    TokenCsrf csrf(CsrfToken csrf) {
        return new TokenCsrf(csrf.getToken(), csrf.getHeaderName());
    }

    @GetMapping("/api/sesion")
    SesionActual sesion(Authentication autenticacion) {
        Usuario usuario = usuarios.findByCorreo(autenticacion.getName())
                .filter(Usuario::isActivo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        return new SesionActual(usuario.getNombre(), usuario.getCorreo(), usuario.getRol().name());
    }
}
