package com.entreestantes.usuarios;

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
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SesionIntegracionTests {
    @LocalServerPort
    private int puerto;
    @Autowired
    private UsuarioRepositorio usuarios;
    @Autowired
    private PasswordEncoder encoder;

    @Test
    void protegeLaSesionConContrasenaYCsrf() throws Exception {
        Usuario usuario = usuarios.saveAndFlush(new Usuario("Lector", "sesion-test@ejemplo.com",
                encoder.encode("clave-prueba"), Rol.LECTOR));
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
            assertThat(sesion.body()).contains("sesion-test@ejemplo.com", "LECTOR").doesNotContain("clave-prueba");

            assertThat(post(cliente, "/api/sesion/cerrar", "", null).statusCode()).isEqualTo(403);
            assertThat(post(cliente, "/api/sesion/cerrar", "", token(cliente)).statusCode()).isEqualTo(204);
            assertThat(get(cliente, "/api/sesion").statusCode()).isEqualTo(401);
        } finally {
            usuarios.deleteById(usuario.getId());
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

    private URI uri(String ruta) {
        return URI.create("http://localhost:" + puerto + ruta);
    }
}
