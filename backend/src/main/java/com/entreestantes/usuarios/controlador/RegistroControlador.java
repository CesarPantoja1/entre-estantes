package com.entreestantes.usuarios.controlador;

import com.entreestantes.usuarios.dto.SolicitudRegistro;
import com.entreestantes.usuarios.servicio.CorreoRegistradoException;
import com.entreestantes.usuarios.servicio.UsuarioServicio;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
class RegistroControlador {
    private final UsuarioServicio usuarios;

    RegistroControlador(UsuarioServicio usuarios) {
        this.usuarios = usuarios;
    }

    @PostMapping("/api/registro")
    @ResponseStatus(HttpStatus.CREATED)
    void registrar(@RequestBody SolicitudRegistro solicitud) {
        try {
            usuarios.registrarLector(solicitud.nombre(), solicitud.correo(), solicitud.contrasena());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage(), ex);
        } catch (CorreoRegistradoException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ex.getMessage(), ex);
        }
    }
}
