package com.entreestantes.usuarios;

import com.entreestantes.usuarios.entidad.Usuario;
import com.entreestantes.usuarios.entidad.Rol;
import com.entreestantes.usuarios.repositorio.UsuarioRepositorio;

import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(SesionIntegracionTests.RutasDePrueba.class)
class SesionIntegracionTests {
    @TestConfiguration
    @RestController
    static class RutasDePrueba {
        @GetMapping("/api/gestion/prueba-autorizacion")
        String gestion() { return "gestión autorizada"; }

        @GetMapping("/api/mostrador/prueba-autorizacion")
        String mostrador() { return "mostrador autorizado"; }
    }
    @LocalServerPort
    private int puerto;
    @Autowired
    private UsuarioRepositorio usuarios;
    @Autowired
    private PasswordEncoder encoder;
    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void autorizaGestionYMostradorSegunRol() throws Exception {
        Usuario lector = usuarios.saveAndFlush(new Usuario("Lector", "roles-lector@ejemplo.com", encoder.encode("clave-prueba"), Rol.LECTOR));
        Usuario personal = usuarios.saveAndFlush(new Usuario("Personal", "roles-personal@ejemplo.com", encoder.encode("clave-prueba"), Rol.PERSONAL));
        Usuario gerente = usuarios.saveAndFlush(new Usuario("Gerente", "roles-gerente@ejemplo.com", encoder.encode("clave-prueba"), Rol.GERENTE));
        try (HttpClient cliente = HttpClient.newBuilder().cookieHandler(new CookieManager()).build()) {
            String gestion = "/api/gestion/prueba-autorizacion";
            String mostrador = "/api/mostrador/prueba-autorizacion";
            assertThat(get(cliente, gestion).statusCode()).isEqualTo(401);
            assertThat(get(cliente, mostrador).statusCode()).isEqualTo(401);

            iniciarSesion(cliente, "roles-lector");
            assertThat(get(cliente, gestion).statusCode()).isEqualTo(403);
            assertThat(get(cliente, mostrador).statusCode()).isEqualTo(403);
            cerrarSesion(cliente);

            iniciarSesion(cliente, "roles-personal");
            assertThat(get(cliente, gestion).statusCode()).isEqualTo(403);
            assertThat(get(cliente, mostrador).statusCode()).isEqualTo(200);
            cerrarSesion(cliente);

            iniciarSesion(cliente, "roles-gerente");
            assertThat(get(cliente, gestion).statusCode()).isEqualTo(200);
            assertThat(get(cliente, mostrador).statusCode()).isEqualTo(200);
        } finally {
            usuarios.deleteById(lector.getId());
            usuarios.deleteById(personal.getId());
            usuarios.deleteById(gerente.getId());
        }
    }

    private void iniciarSesion(HttpClient cliente, String usuario) throws Exception {
        assertThat(post(cliente, "/api/sesion", "correo=" + usuario + "%40ejemplo.com&contrasena=clave-prueba", token(cliente)).statusCode()).isEqualTo(204);
    }

    private void cerrarSesion(HttpClient cliente) throws Exception {
        assertThat(post(cliente, "/api/sesion/cerrar", "", token(cliente)).statusCode()).isEqualTo(204);
    }

    @Test
    void invalidaSesionCuandoCambiaElRolOSeDesactivaLaCuenta() throws Exception {
        Usuario usuario = usuarios.saveAndFlush(new Usuario("Usuario", "vigencia-test@ejemplo.com",
                encoder.encode("clave-prueba"), Rol.GERENTE));
        try (HttpClient cliente = HttpClient.newBuilder().cookieHandler(new CookieManager()).build()) {
            assertThat(post(cliente, "/api/sesion", "correo=vigencia-test%40ejemplo.com&contrasena=clave-prueba", token(cliente)).statusCode()).isEqualTo(204);
            assertThat(get(cliente, "/api/sesion").body()).contains("GERENTE");
            jdbc.update("UPDATE usuario SET rol = 'LECTOR' WHERE id = ?", usuario.getId());
            assertThat(get(cliente, "/api/sesion").statusCode()).isEqualTo(401);
            assertThat(post(cliente, "/api/sesion", "correo=vigencia-test%40ejemplo.com&contrasena=clave-prueba", token(cliente)).statusCode()).isEqualTo(204);
            assertThat(get(cliente, "/api/sesion").body()).contains("LECTOR");
            jdbc.update("UPDATE usuario SET activo = false WHERE id = ?", usuario.getId());
            assertThat(get(cliente, "/api/sesion").statusCode()).isEqualTo(401);
            assertThat(post(cliente, "/api/sesion", "correo=vigencia-test%40ejemplo.com&contrasena=clave-prueba", token(cliente)).statusCode()).isEqualTo(401);
            assertThat(get(cliente, "/api/libros").statusCode()).isEqualTo(200);
        } finally {
            usuarios.deleteById(usuario.getId());
        }
    }

    @Test
    void registraSoloLectoresConContrasenaProtegidaYCsrf() throws Exception {
        String correo = "registro-test@ejemplo.com";
        try (HttpClient cliente = HttpClient.newBuilder().cookieHandler(new CookieManager()).build()) {
            String cuerpo = "{\"nombre\":\"Ana\",\"correo\":\" REGISTRO-TEST@EJEMPLO.COM \",\"contrasena\":\"clave-segura\"}";
            assertThat(registro(cliente, cuerpo, null).statusCode()).isEqualTo(403);
            String csrf = token(cliente);
            assertThat(registro(cliente, "{\"nombre\":\"Ana\",\"correo\":\"invalido\",\"contrasena\":\"corta\"}", csrf).statusCode()).isEqualTo(400);
            assertThat(registro(cliente, cuerpo, csrf).statusCode()).isEqualTo(201);
            Usuario usuario = usuarios.findByCorreo(correo).orElseThrow();
            assertThat(usuario.getRol()).isEqualTo(Rol.LECTOR);
            assertThat(usuario.getContrasenaHash()).isNotEqualTo("clave-segura");
            assertThat(encoder.matches("clave-segura", usuario.getContrasenaHash())).isTrue();
            assertThat(registro(cliente, cuerpo, csrf).statusCode()).isEqualTo(409);
            assertThat(post(cliente, "/api/sesion", "correo=registro-test%40ejemplo.com&contrasena=clave-segura", csrf).statusCode()).isEqualTo(204);
        } finally {
            usuarios.findByCorreo(correo).ifPresent(usuarios::delete);
        }
    }

    @Test
    void protegeLaSesionConContrasenaYCsrf() throws Exception {
        Usuario usuario = usuarios.saveAndFlush(new Usuario("Lector", "sesion-test@ejemplo.com",
                encoder.encode("clave-prueba"), Rol.LECTOR));
        Usuario otro = usuarios.saveAndFlush(new Usuario("Gerente", "otro-test@ejemplo.com",
                encoder.encode("otra-clave"), Rol.GERENTE));
        try (HttpClient cliente = HttpClient.newBuilder().cookieHandler(new CookieManager()).build()) {
            assertThat(get(cliente, "/api/libros").statusCode()).isEqualTo(200);
            assertThat(get(cliente, "/api/sesion").statusCode()).isEqualTo(401);
            assertThat(post(cliente, "/api/sesion", "correo=sesion-test%40ejemplo.com&contrasena=clave-prueba", null).statusCode())
                    .isEqualTo(403);

            String token = token(cliente);
            assertThat(post(cliente, "/api/sesion", "correo=sesion-test%40ejemplo.com&contrasena=incorrecta", token).statusCode())
                    .isEqualTo(401);
            assertThat(post(cliente, "/api/sesion", "correo=SESION-TEST%40EJEMPLO.COM&contrasena=clave-prueba", token).statusCode())
                    .isEqualTo(204);
            HttpResponse<String> sesion = get(cliente, "/api/sesion");
            assertThat(sesion.statusCode()).isEqualTo(200);
            assertThat(sesion.body()).contains("\"nombre\":\"Lector\"", "sesion-test@ejemplo.com", "LECTOR")
                    .doesNotContain("clave-prueba", "contrasena", "hash");
            HttpResponse<String> intento = get(cliente, "/api/sesion?correo=otro-test%40ejemplo.com");
            assertThat(intento.body()).contains("sesion-test@ejemplo.com").doesNotContain("otro-test@ejemplo.com", "GERENTE");

            assertThat(post(cliente, "/api/sesion/cerrar", "", null).statusCode()).isEqualTo(403);
            assertThat(post(cliente, "/api/sesion/cerrar", "", token(cliente)).statusCode()).isEqualTo(204);
            assertThat(get(cliente, "/api/sesion").statusCode()).isEqualTo(401);
        } finally {
            usuarios.deleteById(usuario.getId());
            usuarios.deleteById(otro.getId());
        }
    }

    private String token(HttpClient cliente) throws Exception {
        HttpResponse<String> respuesta = get(cliente, "/api/csrf");
        assertThat(respuesta.statusCode()).isEqualTo(200);
        var coincidencia = Pattern.compile("\"token\":\"([^\"]+)\"").matcher(respuesta.body());
        assertThat(coincidencia.find()).isTrue();
        return coincidencia.group(1);
    }

    private HttpResponse<String> get(HttpClient cliente, String ruta) throws Exception {
        return cliente.send(HttpRequest.newBuilder(uri(ruta)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(HttpClient cliente, String ruta, String cuerpo, String token) throws Exception {
        var solicitud = HttpRequest.newBuilder(uri(ruta))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo));
        if (token != null) solicitud.header("X-CSRF-TOKEN", token);
        return cliente.send(solicitud.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> registro(HttpClient cliente, String cuerpo, String token) throws Exception {
        var solicitud = HttpRequest.newBuilder(uri("/api/registro"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo));
        if (token != null) solicitud.header("X-CSRF-TOKEN", token);
        return cliente.send(solicitud.build(), HttpResponse.BodyHandlers.ofString());
    }

    private URI uri(String ruta) {
        return URI.create("http://localhost:" + puerto + ruta);
    }
}
