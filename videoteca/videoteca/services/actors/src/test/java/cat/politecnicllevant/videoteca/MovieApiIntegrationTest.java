package cat.politecnicllevant.videoteca;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Prueba de integración del CRUD de películas: arranca la aplicación completa
 * con el perfil "h2" (H2 en memoria, sin Docker) contra un puerto aleatorio,
 * y consume la API con {@link TestRestTemplate} (en Boot 4 vive en el módulo
 * spring-boot-resttestclient).
 *
 * <p>Cada clase de test usa su propia URL de H2 (ver {@link #fuentesDePropiedades})
 * para que los contextos de Spring no compartan la base de datos en memoria:
 * el ddl-auto del perfil h2 es create-drop, y un contexto destruiría el
 * esquema del otro si compartieran la misma URL.
 *
 * <p>Los cuerpos de respuesta se interpretan como JSON genérico
 * ({@link JsonNode}) para no acoplar la prueba a un DTO concreto.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@ActiveProfiles("h2")
class MovieApiIntegrationTest {

    private static final ObjectMapper JSON = new ObjectMapper();

    /** Ruta base de la API (convención /api/v1 del proyecto). */
    private static final String BASE = "/api/v1/movies";

    @Autowired
    private TestRestTemplate restTemplate;

    @DynamicPropertySource
    static void fuentesDePropiedades(DynamicPropertyRegistry registry) {
        // URL de H2 propia para esta clase: no compartir la BD en memoria
        // con el contexto de ActorIntegrationTest/ActorsServiceApplicationTests.
        registry.add("spring.datasource.url",
                () -> "jdbc:h2:mem:movies_it;MODE=MariaDB;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE");
    }

    private static final String CUERPO_CREACION = """
            {
              "title": "Pulp Fiction",
              "description": "Two hit men must collect a debt from a boxer.",
              "releaseYear": 1994,
              "durationMinutes": 154,
              "genre": "Crime",
              "posterUrl": "https://example.com/pulp-fiction.jpg"
            }
            """;

    /** Envía el JSON con {@code Content-Type: application/json} explícito. */
    private static HttpEntity<String> entidadJson(String json) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<>(json, headers);
    }

    /** Parsea el cuerpo (String) de la respuesta a un árbol JSON. */
    private static JsonNode json(ResponseEntity<String> response) throws Exception {
        return JSON.readTree(response.getBody());
    }

    /** Crea una película con el cuerpo indicado y devuelve su id (UUID). */
    private String crearPelicula(String cuerpo) throws Exception {
        ResponseEntity<String> created =
                restTemplate.exchange(BASE, HttpMethod.POST, entidadJson(cuerpo), String.class);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        String id = json(created).get("id").asText();
        assertThat(UUID.fromString(id)).isNotNull(); // el id devuelto es un UUID bien formado
        return id;
    }

    @Test
    void crearPelicula_debeDevolver201ConLocation() throws Exception {
        ResponseEntity<String> created =
                restTemplate.exchange(BASE, HttpMethod.POST, entidadJson(CUERPO_CREACION), String.class);

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        JsonNode creado = json(created);
        String id = creado.get("id").asText();
        assertThat(UUID.fromString(id)).isNotNull();
        assertThat(creado.get("title").asText()).isEqualTo("Pulp Fiction");
        assertThat(creado.get("releaseYear").asInt()).isEqualTo(1994);
        assertThat(creado.get("durationMinutes").asInt()).isEqualTo(154);
        assertThat(creado.get("createdAt").isMissingNode()).isFalse();
        assertThat(creado.get("updatedAt").isMissingNode()).isFalse();
        // Cabecera Location absoluta: scheme://host:port/api/v1/movies/{id}
        assertThat(created.getHeaders().getLocation().toString())
                .startsWith("http://")
                .endsWith(BASE + "/" + id);
    }

    @Test
    void buscarPorId_debeDevolver200() throws Exception {
        String id = crearPelicula(CUERPO_CREACION);

        ResponseEntity<String> found = restTemplate.getForEntity(BASE + "/" + id, String.class);
        assertThat(found.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode pelicula = json(found);
        assertThat(pelicula.get("id").asText()).isEqualTo(id);
        assertThat(pelicula.get("title").asText()).isEqualTo("Pulp Fiction");
        assertThat(pelicula.get("posterUrl").asText()).isEqualTo("https://example.com/pulp-fiction.jpg");
    }

    @Test
    void buscarPorIdInexistente_debeDevolver404ProblemJson() throws Exception {
        UUID idInexistente = UUID.randomUUID();

        ResponseEntity<String> response =
                restTemplate.getForEntity(BASE + "/" + idInexistente, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        // RFC 9457: content-type problem+json y detalle con el id
        assertThat(response.getHeaders().getContentType().toString())
                .startsWith("application/problem+json");
        assertThat(json(response).get("detail").asText()).contains(idInexistente.toString());
    }

    @Test
    void idMalformadoEnPath_debeDevolver400() {
        ResponseEntity<String> response =
                restTemplate.getForEntity(BASE + "/no-es-un-uuid", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void actualizarConPut_debeDevolver200YReemplazoCompleto() throws Exception {
        String id = crearPelicula(CUERPO_CREACION);

        // PUT sin description ni posterUrl: reemplazo completo (los campos se vacían)
        ResponseEntity<String> put = restTemplate.exchange(BASE + "/" + id, HttpMethod.PUT,
                entidadJson("""
                        {
                          "title": "Pulp Fiction (extended)",
                          "releaseYear": 1994,
                          "durationMinutes": 162
                        }
                        """), String.class);

        assertThat(put.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode actualizada = json(put);
        assertThat(actualizada.get("id").asText()).isEqualTo(id);
        assertThat(actualizada.get("title").asText()).isEqualTo("Pulp Fiction (extended)");
        assertThat(actualizada.get("durationMinutes").asInt()).isEqualTo(162);
        assertThat(actualizada.get("description").isNull()).isTrue(); // no enviada → vaciada
        assertThat(actualizada.get("posterUrl").isNull()).isTrue(); // no enviada → vaciada
    }

    @Test
    void eliminar_debeDevolver204Y404Posterior() throws Exception {
        String id = crearPelicula(CUERPO_CREACION);

        ResponseEntity<String> delete =
                restTemplate.exchange(BASE + "/" + id, HttpMethod.DELETE, null, String.class);
        assertThat(delete.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        ResponseEntity<String> afterDelete = restTemplate.getForEntity(BASE + "/" + id, String.class);
        assertThat(afterDelete.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void listarConFiltroPorTitulo_debeDevolverLasCoincidencias() throws Exception {
        crearPelicula("""
                {
                  "title": "Interstellar",
                  "releaseYear": 2014,
                  "durationMinutes": 148,
                  "genre": "Sci-Fi"
                }
                """);

        ResponseEntity<String> list =
                restTemplate.getForEntity(BASE + "?title=interst", String.class);

        assertThat(list.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode pagina = json(list);
        assertThat(pagina.get("content").get(0).get("title").asText()).isEqualTo("Interstellar");
        assertThat(pagina.get("totalElements").asInt()).isEqualTo(1);
    }

    @Test
    void crearConTituloVacio_debeDevolver400() throws Exception {
        ResponseEntity<String> response =
                restTemplate.exchange(BASE, HttpMethod.POST, entidadJson("{ \"title\": \"  \" }"), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(json(response).get("errors").get("title").asText())
                .contains("obligatorio");
    }

    @Test
    void crearConAnioFueraDeRango_debeDevolver400() throws Exception {
        ResponseEntity<String> response = restTemplate.exchange(BASE, HttpMethod.POST,
                entidadJson("""
                        {
                          "title": "Cine primitivo",
                          "releaseYear": 1887
                        }
                        """), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(json(response).get("errors").get("releaseYear").asText())
                .contains("1888");
    }

    @Test
    void crearConUrlPosterInvalida_debeDevolver400() throws Exception {
        ResponseEntity<String> response = restTemplate.exchange(BASE, HttpMethod.POST,
                entidadJson("""
                        {
                          "title": "Pelicula Sin Poster",
                          "posterUrl": "ftp://example.com/pelicula.jpg"
                        }
                        """), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(json(response).get("errors").get("posterUrl")).isNotNull();
    }

    // ------------------------------------------------- cuerpos malformados (M1)

    @Test
    void crearConCuerpoMalformado_debeDevolver400ProblemJson() throws Exception {
        ResponseEntity<String> response =
                restTemplate.exchange(BASE, HttpMethod.POST, entidadJson("{ \"title\": "), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        // RFC 9457: content-type problem+json y detalle genérico (no el stack de Jackson)
        assertThat(response.getHeaders().getContentType().toString())
                .startsWith("application/problem+json");
        assertThat(json(response).get("detail").asText()).isNotBlank();
    }
}
