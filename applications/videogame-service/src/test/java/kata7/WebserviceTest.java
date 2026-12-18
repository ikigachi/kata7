package kata7;

import com.google.gson.JsonParser;
import io.javalin.Javalin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.*;

class WebserviceTest {
    private static final String CATALOG_PATH = "/api/v1/videogames";

    @Test
    void listsVideogamesAndNodeIdentity() throws Exception {
        withService((client, base) -> {
            var response = get(client, base + CATALOG_PATH);
            assertEquals(200, response.statusCode());
            assertTrue(response.headers().firstValue("Content-Type").orElseThrow().startsWith("application/json"));
            assertEquals("node-test", response.headers().firstValue("X-Node").orElseThrow());
            var games = JsonParser.parseString(response.body()).getAsJsonArray();
            assertEquals(3, games.size());
            assertEquals("Celeste", games.get(0).getAsJsonObject().get("title").getAsString());
        });
    }

    @ParameterizedTest
    @CsvSource({"celeste,Celeste,Platformer,2018", "hades,Hades,Roguelike,2020", "stardew-valley,Stardew Valley,Simulation,2016"})
    void returnsVideogameDetails(String id, String title, String genre, int releaseYear) throws Exception {
        withService((client, base) -> {
            var response = get(client, base + CATALOG_PATH + "/" + id);
            assertEquals(200, response.statusCode());
            var game = JsonParser.parseString(response.body()).getAsJsonObject();
            assertEquals(id, game.get("id").getAsString());
            assertEquals(title, game.get("title").getAsString());
            assertEquals(genre, game.get("genre").getAsString());
            assertEquals(releaseYear, game.get("releaseYear").getAsInt());
        });
    }

    @Test
    void exposesHealthEndpoint() throws Exception {
        withService((client, base) -> {
            var response = get(client, base + "/health");
            assertEquals(200, response.statusCode());
            assertEquals("OK", response.body());
        });
    }

    @Test
    void returnsNotFoundForUnknownVideogame() throws Exception {
        withService((client, base) -> {
            var response = get(client, base + CATALOG_PATH + "/missing");
            assertEquals(404, response.statusCode());
            assertTrue(response.headers().firstValue("Content-Type").orElseThrow().startsWith("application/json"));
            assertEquals("Videogame not found",
                    JsonParser.parseString(response.body()).getAsJsonObject().get("error").getAsString());
        });
    }

    private void withService(ServiceAssertion assertion) throws Exception {
        Javalin app = new Webservice("node-test", "127.0.0.1", 0).start();
        try (HttpClient client = HttpClient.newHttpClient()) {
            assertion.check(client, "http://127.0.0.1:" + app.port());
        } finally { app.stop(); }
    }

    private HttpResponse<String> get(HttpClient client, String url) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create(url)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    @FunctionalInterface
    private interface ServiceAssertion {
        void check(HttpClient client, String base) throws Exception;
    }
}
