package com.entreestantes.usuarios;

import com.entreestantes.usuarios.entidad.Usuario;
import com.entreestantes.usuarios.entidad.Rol;
import com.entreestantes.usuarios.repositorio.UsuarioRepositorio;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class UsuarioPersistenciaTests {
    @Autowired
    private UsuarioRepositorio usuarios;

    @Test
    void guardaUnUsuarioConCorreoNormalizadoYRol() {
        Usuario creado = usuarios.saveAndFlush(new Usuario(" Ana ", " ANA@EJEMPLO.COM ", "hash-de-prueba", Rol.LECTOR));

        assertThat(usuarios.findByCorreo("ana@ejemplo.com")).get().satisfies(usuario -> {
            assertThat(usuario.getId()).isEqualTo(creado.getId());
            assertThat(usuario.getNombre()).isEqualTo("Ana");
            assertThat(usuario.getRol()).isEqualTo(Rol.LECTOR);
            assertThat(usuario.isActivo()).isTrue();
        });
    }

    @Test
    void rechazaCorreosDuplicadosAunqueCambienMayusculas() {
        usuarios.saveAndFlush(new Usuario("Ana", "ana@ejemplo.com", "hash-de-prueba", Rol.LECTOR));
        assertThatThrownBy(() -> usuarios.saveAndFlush(
                new Usuario("Otra", " ANA@EJEMPLO.COM ", "otro-hash", Rol.GERENTE)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
