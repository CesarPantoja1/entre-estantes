package com.entreestantes.usuarios;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SesionControlador {
    record TokenCsrf(String token, String encabezado) {}
    record SesionActual(String correo, String rol) {}

    @GetMapping("/api/csrf")
    TokenCsrf csrf(CsrfToken csrf) {
        return new TokenCsrf(csrf.getToken(), csrf.getHeaderName());
    }

    @GetMapping("/api/sesion")
    SesionActual sesion(Authentication autenticacion) {
        String rol = autenticacion.getAuthorities().stream().map(Object::toString)
                .filter(autoridad -> autoridad.startsWith("ROLE_"))
                .findFirst().orElseThrow();
        return new SesionActual(autenticacion.getName(), rol.substring(5));
    }
}
