package com.entreestantes.catalogo;

import java.net.CookieManager;
import java.io.ByteArrayOutputStream;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Pattern;

import com.entreestantes.usuarios.entidad.Rol;
import com.entreestantes.usuarios.entidad.Usuario;
import com.entreestantes.usuarios.repositorio.UsuarioRepositorio;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GestionCatalogoIntegracionTests {
    @LocalServerPort private int puerto;
    @Autowired private UsuarioRepositorio usuarios;
    @Autowired private PasswordEncoder encoder;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void dosRetirosSimultaneosSoloPermitenUnExito() throws Exception {
        Usuario gerente = usuarios.saveAndFlush(new Usuario("Gerente", "concurrencia-gerente@ejemplo.com", encoder.encode("clave-prueba"), Rol.GERENTE));
        Long libroId = jdbc.queryForObject("INSERT INTO libro(titulo, autor, genero, sinopsis) VALUES ('Concurrencia','Autor','Novela','') RETURNING id", Long.class);
        Long ejemplarId = jdbc.queryForObject("INSERT INTO ejemplar(libro_id, codigo, estado) VALUES (?, 'RETIRO-CONCURRENTE-01', 'DISPONIBLE') RETURNING id", Long.class, libroId);
        try (HttpClient primero = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();
             HttpClient segundo = HttpClient.newBuilder().cookieHandler(new CookieManager()).build()) {
            iniciar(primero, "concurrencia-gerente");
            iniciar(segundo, "concurrencia-gerente");
            String ruta = "/api/gestion/ejemplares/" + ejemplarId + "/retiro";
            HttpRequest solicitudUno = HttpRequest.newBuilder(uri(ruta)).header("X-CSRF-TOKEN", token(primero))
                    .POST(HttpRequest.BodyPublishers.noBody()).build();
            HttpRequest solicitudDos = HttpRequest.newBuilder(uri(ruta)).header("X-CSRF-TOKEN", token(segundo))
                    .POST(HttpRequest.BodyPublishers.noBody()).build();
            var respuestaUno = primero.sendAsync(solicitudUno, HttpResponse.BodyHandlers.ofString());
            var respuestaDos = segundo.sendAsync(solicitudDos, HttpResponse.BodyHandlers.ofString());
            assertThat(java.util.List.of(respuestaUno.join().statusCode(), respuestaDos.join().statusCode()))
                    .containsExactlyInAnyOrder(200, 409);
            assertThat(jdbc.queryForObject("SELECT estado FROM ejemplar WHERE id = ?", String.class, ejemplarId)).isEqualTo("RETIRADO");
        } finally {
            jdbc.update("DELETE FROM ejemplar WHERE id = ?", ejemplarId);
            jdbc.update("DELETE FROM libro WHERE id = ?", libroId);
            usuarios.deleteById(gerente.getId());
        }
    }

    @Test
    void guardaFotosValidasYRestringeSuAcceso() throws Exception {
        Usuario gerente = usuarios.saveAndFlush(new Usuario("Gerente", "foto-gerente@ejemplo.com", encoder.encode("clave-prueba"), Rol.GERENTE));
        Usuario lector = usuarios.saveAndFlush(new Usuario("Lector", "foto-lector@ejemplo.com", encoder.encode("clave-prueba"), Rol.LECTOR));
        Long libroId = jdbc.queryForObject("INSERT INTO libro(titulo, autor, genero, sinopsis) VALUES ('Foto','Autor','Novela','') RETURNING id", Long.class);
        Long ejemplarId = jdbc.queryForObject("INSERT INTO ejemplar(libro_id, codigo, estado) VALUES (?, 'FOTO-PRUEBA-01', 'DISPONIBLE') RETURNING id", Long.class, libroId);
        String ruta = "/api/gestion/ejemplares/" + ejemplarId + "/foto";
        try (HttpClient cliente = HttpClient.newBuilder().cookieHandler(new CookieManager()).build()) {
            assertThat(get(cliente, ruta).statusCode()).isEqualTo(401);
            iniciar(cliente, "foto-lector");
            assertThat(get(cliente, ruta).statusCode()).isEqualTo(403);
            assertThat(subirFoto(cliente, ruta, imagen("png"), token(cliente)).statusCode()).isEqualTo(403);
            salir(cliente);
            iniciar(cliente, "foto-gerente");
            assertThat(get(cliente, ruta).statusCode()).isEqualTo(404);
            assertThat(subirFoto(cliente, ruta, imagen("png"), null).statusCode()).isEqualTo(403);
            String csrf = token(cliente);
            assertThat(subirFoto(cliente, ruta, "no es imagen".getBytes(StandardCharsets.UTF_8), csrf).statusCode()).isEqualTo(400);
            assertThat(subirFoto(cliente, ruta, new byte[2 * 1024 * 1024 + 1], csrf).statusCode()).isEqualTo(413);
            assertThat(subirFoto(cliente, "/api/gestion/ejemplares/9223372036854775807/foto", imagen("png"), csrf).statusCode()).isEqualTo(404);
            byte[] png = imagen("png");
            assertThat(subirFoto(cliente, ruta, png, csrf).statusCode()).isEqualTo(204);
            HttpResponse<byte[]> respuesta = cliente.send(HttpRequest.newBuilder(uri(ruta)).GET().build(), HttpResponse.BodyHandlers.ofByteArray());
            assertThat(respuesta.statusCode()).isEqualTo(200);
            assertThat(respuesta.headers().firstValue("Content-Type")).hasValue("image/png");
            assertThat(respuesta.body()).isEqualTo(png);
            byte[] jpg = imagen("jpeg");
            assertThat(subirFoto(cliente, ruta, jpg, csrf).statusCode()).isEqualTo(204);
            HttpResponse<byte[]> reemplazo = cliente.send(HttpRequest.newBuilder(uri(ruta)).GET().build(), HttpResponse.BodyHandlers.ofByteArray());
            assertThat(reemplazo.headers().firstValue("Content-Type")).hasValue("image/jpeg");
            assertThat(reemplazo.body()).isEqualTo(jpg);
        } finally {
            jdbc.update("DELETE FROM foto_ejemplar WHERE ejemplar_id = ?", ejemplarId);
            jdbc.update("DELETE FROM ejemplar WHERE id = ?", ejemplarId);
            jdbc.update("DELETE FROM libro WHERE id = ?", libroId);
            usuarios.deleteById(gerente.getId());
            usuarios.deleteById(lector.getId());
        }
    }

    private byte[] imagen(String formato) throws Exception {
        var salida = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), formato, salida);
        return salida.toByteArray();
    }

    private HttpResponse<String> subirFoto(HttpClient cliente, String ruta, byte[] datos, String csrf) throws Exception {
        var salida = new ByteArrayOutputStream();
        salida.write("--limite-prueba\r\nContent-Disposition: form-data; name=\"archivo\"; filename=\"foto\"\r\nContent-Type: application/octet-stream\r\n\r\n".getBytes(StandardCharsets.UTF_8));
        salida.write(datos);
        salida.write("\r\n--limite-prueba--\r\n".getBytes(StandardCharsets.UTF_8));
        var solicitud = HttpRequest.newBuilder(uri(ruta)).header("Content-Type", "multipart/form-data; boundary=limite-prueba")
                .PUT(HttpRequest.BodyPublishers.ofByteArray(salida.toByteArray()));
        if (csrf != null) solicitud.header("X-CSRF-TOKEN", csrf);
        return cliente.send(solicitud.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void registraYRetiraEjemplaresSinPermitirEstadosOcupados() throws Exception {
        Usuario gerente = usuarios.saveAndFlush(new Usuario("Gerente", "ejemplares-gerente@ejemplo.com", encoder.encode("clave-prueba"), Rol.GERENTE));
        Usuario lector = usuarios.saveAndFlush(new Usuario("Lector", "ejemplares-lector@ejemplo.com", encoder.encode("clave-prueba"), Rol.LECTOR));
        Long libroId = jdbc.queryForObject("INSERT INTO libro(titulo, autor, genero, sinopsis) VALUES ('Libro de prueba','Autor','Novela','') RETURNING id", Long.class);
        String ruta = "/api/gestion/libros/" + libroId + "/ejemplares";
        try (HttpClient cliente = HttpClient.newBuilder().cookieHandler(new CookieManager()).build()) {
            String datos = "{\"codigo\":\"EJEMPLAR-PRUEBA-01\"}";
            assertThat(get(cliente, ruta).statusCode()).isEqualTo(401);
            assertThat(escribir(cliente, "POST", ruta, datos, token(cliente)).statusCode()).isEqualTo(401);
            iniciar(cliente, "ejemplares-lector");
            assertThat(get(cliente, ruta).statusCode()).isEqualTo(403);
            assertThat(escribir(cliente, "POST", ruta, datos, token(cliente)).statusCode()).isEqualTo(403);
            salir(cliente);
            iniciar(cliente, "ejemplares-gerente");
            assertThat(get(cliente, ruta).body()).contains("\"total\":0", "\"ejemplares\":[]");
            assertThat(get(cliente, ruta + "?pagina=-1").statusCode()).isEqualTo(400);
            assertThat(get(cliente, ruta + "?tamano=101").statusCode()).isEqualTo(400);
            assertThat(get(cliente, "/api/gestion/libros/9223372036854775807/ejemplares").statusCode()).isEqualTo(404);
            assertThat(escribir(cliente, "POST", ruta, datos, null).statusCode()).isEqualTo(403);
            String csrf = token(cliente);
            assertThat(escribir(cliente, "POST", ruta, "{\"codigo\":\" \"}", csrf).statusCode()).isEqualTo(400);
            assertThat(escribir(cliente, "POST", "/api/gestion/libros/9223372036854775807/ejemplares", datos, csrf).statusCode()).isEqualTo(404);
            HttpResponse<String> creado = escribir(cliente, "POST", ruta, datos, csrf);
            assertThat(creado.statusCode()).isEqualTo(201);
            var id = Pattern.compile("\"id\":(\\d+)").matcher(creado.body());
            assertThat(id.find()).isTrue();
            long ejemplarId = Long.parseLong(id.group(1));
            assertThat(get(cliente, creado.headers().firstValue("Location").orElseThrow()).body()).contains("DISPONIBLE");
            assertThat(get(cliente, ruta + "?pagina=0&tamano=1").body()).contains("EJEMPLAR-PRUEBA-01", "\"total\":1");
            assertThat(get(cliente, ruta + "?pagina=1&tamano=1").body()).contains("\"ejemplares\":[]", "\"total\":1");
            assertThat(escribir(cliente, "POST", ruta, datos, csrf).statusCode()).isEqualTo(409);
            assertThat(get(cliente, "/api/libros/" + libroId).body()).contains("\"ejemplaresDisponibles\":1");
            for (String estado : new String[] {"RESERVADO", "PRESTADO", "RETIRADO"}) {
                jdbc.update("UPDATE ejemplar SET estado = ? WHERE id = ?", estado, ejemplarId);
                assertThat(escribir(cliente, "POST", "/api/gestion/ejemplares/" + ejemplarId + "/retiro", "", csrf).statusCode()).isEqualTo(409);
            }
            jdbc.update("UPDATE ejemplar SET estado = 'EN_MANTENIMIENTO' WHERE id = ?", ejemplarId);
            assertThat(escribir(cliente, "POST", "/api/gestion/ejemplares/" + ejemplarId + "/retiro", "", csrf).body()).contains("RETIRADO");
            assertThat(get(cliente, ruta).body()).contains("EJEMPLAR-PRUEBA-01", "RETIRADO");
            assertThat(get(cliente, "/api/libros/" + libroId).body()).contains("\"ejemplaresDisponibles\":0");
            assertThat(escribir(cliente, "POST", "/api/gestion/ejemplares/9223372036854775807/retiro", "", csrf).statusCode()).isEqualTo(404);
        } finally {
            jdbc.update("DELETE FROM ejemplar WHERE libro_id = ?", libroId);
            jdbc.update("DELETE FROM libro WHERE id = ?", libroId);
            usuarios.deleteById(gerente.getId());
            usuarios.deleteById(lector.getId());
        }
    }

    @Test
    void soloGerentePuedeCrearYEditarTitulosValidos() throws Exception {
        Usuario gerente = usuarios.saveAndFlush(new Usuario("Gerente", "gestion-gerente@ejemplo.com", encoder.encode("clave-prueba"), Rol.GERENTE));
        Usuario lector = usuarios.saveAndFlush(new Usuario("Lector", "gestion-lector@ejemplo.com", encoder.encode("clave-prueba"), Rol.LECTOR));
        Long libroId = null;
        String datos = "{\"titulo\":\"  Libro de gestión  \",\"autor\":\"Autora\",\"genero\":\"Ensayo\",\"sinopsis\":\"Texto inicial\"}";
        try (HttpClient cliente = HttpClient.newBuilder().cookieHandler(new CookieManager()).build()) {
            assertThat(escribir(cliente, "POST", "/api/gestion/libros", datos, token(cliente)).statusCode()).isEqualTo(401);
            iniciar(cliente, "gestion-lector");
            assertThat(escribir(cliente, "POST", "/api/gestion/libros", datos, token(cliente)).statusCode()).isEqualTo(403);
            assertThat(escribir(cliente, "PUT", "/api/gestion/libros/1", datos, token(cliente)).statusCode()).isEqualTo(403);
            salir(cliente);
            iniciar(cliente, "gestion-gerente");
            assertThat(escribir(cliente, "POST", "/api/gestion/libros", datos, null).statusCode()).isEqualTo(403);
            String csrf = token(cliente);
            assertThat(escribir(cliente, "POST", "/api/gestion/libros", "{\"titulo\":\" \"}", csrf).statusCode()).isEqualTo(400);
            HttpResponse<String> creado = escribir(cliente, "POST", "/api/gestion/libros", datos, csrf);
            assertThat(creado.statusCode()).isEqualTo(201);
            var id = Pattern.compile("\"id\":(\\d+)").matcher(creado.body());
            assertThat(id.find()).isTrue();
            libroId = Long.parseLong(id.group(1));
            assertThat(creado.headers().firstValue("Location")).hasValue("/api/libros/" + libroId);
            assertThat(creado.body()).contains("\"titulo\":\"Libro de gestión\"");
            String actualizado = "{\"titulo\":\"Libro actualizado\",\"autor\":\"Otro autor\",\"genero\":\"Novela\",\"sinopsis\":\"Nueva sinopsis\"}";
            assertThat(escribir(cliente, "PUT", "/api/gestion/libros/" + libroId, actualizado, csrf).statusCode()).isEqualTo(200);
            assertThat(get(cliente, "/api/libros/" + libroId).body()).contains("Libro actualizado", "Nueva sinopsis");
            assertThat(escribir(cliente, "PUT", "/api/gestion/libros/9223372036854775807", actualizado, csrf).statusCode()).isEqualTo(404);
        } finally {
            if (libroId != null) jdbc.update("DELETE FROM libro WHERE id = ?", libroId);
            usuarios.deleteById(gerente.getId());
            usuarios.deleteById(lector.getId());
        }
    }

    private void iniciar(HttpClient cliente, String correo) throws Exception {
        String cuerpo = "correo=" + correo + "%40ejemplo.com&contrasena=clave-prueba";
        assertThat(enviar(cliente, "POST", "/api/sesion", cuerpo, "application/x-www-form-urlencoded", token(cliente)).statusCode()).isEqualTo(204);
    }

    private void salir(HttpClient cliente) throws Exception {
        assertThat(enviar(cliente, "POST", "/api/sesion/cerrar", "", "application/x-www-form-urlencoded", token(cliente)).statusCode()).isEqualTo(204);
    }

    private String token(HttpClient cliente) throws Exception {
        var matcher = Pattern.compile("\"token\":\"([^\"]+)\"").matcher(get(cliente, "/api/csrf").body());
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }

    private HttpResponse<String> get(HttpClient cliente, String ruta) throws Exception {
        return cliente.send(HttpRequest.newBuilder(uri(ruta)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> escribir(HttpClient cliente, String metodo, String ruta, String cuerpo, String csrf) throws Exception {
        return enviar(cliente, metodo, ruta, cuerpo, "application/json", csrf);
    }

    private HttpResponse<String> enviar(HttpClient cliente, String metodo, String ruta, String cuerpo, String tipo, String csrf) throws Exception {
        var solicitud = HttpRequest.newBuilder(uri(ruta)).header("Content-Type", tipo)
                .method(metodo, HttpRequest.BodyPublishers.ofString(cuerpo));
        if (csrf != null) solicitud.header("X-CSRF-TOKEN", csrf);
        return cliente.send(solicitud.build(), HttpResponse.BodyHandlers.ofString());
    }

    private URI uri(String ruta) { return URI.create("http://localhost:" + puerto + ruta); }
}
