package com.entreestantes;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class EntreEstantesApiApplicationTests {
	@Autowired
	private JdbcTemplate jdbc;

	@LocalServerPort
	private int port;

	@Test
	void reportsHealthyWhenPostgresIsAvailable() throws Exception {
		assertThat(jdbc.queryForObject("select current_database()", String.class))
				.isEqualTo("entre_estantes_test");

		try (HttpClient client = HttpClient.newHttpClient()) {
			HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/health"))
					.timeout(Duration.ofSeconds(5))
					.GET()
					.build();
			HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

			assertThat(response.statusCode()).isEqualTo(200);
			assertThat(response.body()).contains("\"status\":\"UP\"");
		}
	}

	@Test
	void catalogoMantieneContratoHttpYValidaciones() throws Exception {
		Long id = jdbc.queryForObject(
				"INSERT INTO libro(titulo, autor, genero, sinopsis) VALUES (?, ?, ?, ?) RETURNING id",
				Long.class, "Prueba contrato HTTP", "Autora prueba", "Ensayo", "Sinopsis de prueba");
		try (HttpClient client = HttpClient.newHttpClient()) {
			HttpResponse<String> listado = consultar(client, "/api/libros?buscar=Prueba%20contrato%20HTTP");
			assertThat(listado.statusCode()).isEqualTo(200);
			assertThat(listado.body()).contains("Prueba contrato HTTP", "\"ejemplaresDisponibles\":0", "\"total\":1");
			HttpResponse<String> detalle = consultar(client, "/api/libros/" + id);
			assertThat(detalle.statusCode()).isEqualTo(200);
			assertThat(detalle.body()).contains("Autora prueba", "Sinopsis de prueba");
			assertThat(consultar(client, "/api/libros?pagina=-1").statusCode()).isEqualTo(400);
			assertThat(consultar(client, "/api/libros?tamano=101").statusCode()).isEqualTo(400);
			assertThat(consultar(client, "/api/libros/9223372036854775807").statusCode()).isEqualTo(404);
		} finally {
			jdbc.update("DELETE FROM libro WHERE id = ?", id);
		}
	}

	private HttpResponse<String> consultar(HttpClient cliente, String ruta) throws Exception {
		HttpRequest solicitud = HttpRequest.newBuilder(URI.create("http://localhost:" + port + ruta))
				.timeout(Duration.ofSeconds(5)).GET().build();
		return cliente.send(solicitud, HttpResponse.BodyHandlers.ofString());
	}
}
