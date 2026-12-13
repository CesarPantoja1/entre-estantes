package com.entreestantes.usuarios.seguridad;

import com.entreestantes.usuarios.repositorio.UsuarioRepositorio;

import java.util.Locale;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.SecurityContextHolderFilter;

@Configuration
class SeguridadConfiguracion {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService usuariosAutenticables(UsuarioRepositorio usuarios) {
        return correo -> usuarios.findByCorreo(correo.trim().toLowerCase(Locale.ROOT))
                .map(usuario -> User.withUsername(usuario.getCorreo())
                        .password(usuario.getContrasenaHash())
                        .roles(usuario.getRol().name())
                        .disabled(!usuario.isActivo())
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("Credenciales inválidas"));
    }

    @Bean
    SecurityFilterChain seguridad(HttpSecurity http, UsuarioRepositorio usuarios) throws Exception {
        http.addFilterAfter(new VigenciaSesionFiltro(usuarios), SecurityContextHolderFilter.class)
            .authorizeHttpRequests(reglas -> reglas
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers(HttpMethod.GET, "/api/libros", "/api/libros/**", "/api/health", "/api/csrf").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/sesion", "/api/registro").permitAll()
                .requestMatchers("/api/gestion", "/api/gestion/**").hasRole("GERENTE")
                .requestMatchers("/api/mostrador", "/api/mostrador/**").hasAnyRole("PERSONAL", "GERENTE")
                .anyRequest().authenticated())
            .exceptionHandling(errores -> errores.authenticationEntryPoint(
                    (solicitud, respuesta, excepcion) -> respuesta.sendError(HttpServletResponse.SC_UNAUTHORIZED)))
            .formLogin(formulario -> formulario
                    .loginProcessingUrl("/api/sesion")
                    .usernameParameter("correo")
                    .passwordParameter("contrasena")
                    .successHandler((solicitud, respuesta, autenticacion) -> respuesta.setStatus(HttpServletResponse.SC_NO_CONTENT))
                    .failureHandler((solicitud, respuesta, excepcion) -> respuesta.sendError(HttpServletResponse.SC_UNAUTHORIZED)))
            .logout(salida -> salida.logoutUrl("/api/sesion/cerrar")
                    .logoutSuccessHandler((solicitud, respuesta, autenticacion) -> respuesta.setStatus(HttpServletResponse.SC_NO_CONTENT)));
        return http.build();
    }
}
