package com.entreestantes.usuarios.seguridad;

import com.entreestantes.usuarios.entidad.Usuario;
import com.entreestantes.usuarios.repositorio.UsuarioRepositorio;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Invalida la sesión al detectar un cambio de rol o una cuenta deshabilitada. */
class VigenciaSesionFiltro extends OncePerRequestFilter {
    private final UsuarioRepositorio usuarios;

    VigenciaSesionFiltro(UsuarioRepositorio usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest solicitud, HttpServletResponse respuesta,
            FilterChain cadena) throws ServletException, IOException {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion != null && autenticacion.isAuthenticated()
                && !(autenticacion instanceof AnonymousAuthenticationToken)) {
            boolean vigente = usuarios.findByCorreo(autenticacion.getName())
                    .filter(Usuario::isActivo)
                    .filter(usuario -> autenticacion.getAuthorities().stream()
                            .anyMatch(autoridad -> autoridad.getAuthority().equals("ROLE_" + usuario.getRol().name())))
                    .isPresent();
            if (!vigente) {
                var sesion = solicitud.getSession(false);
                if (sesion != null) sesion.invalidate();
                SecurityContextHolder.clearContext();
            }
        }
        cadena.doFilter(solicitud, respuesta);
    }
}
