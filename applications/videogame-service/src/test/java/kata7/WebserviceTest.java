package kata7;

import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;
import io.javalin.Javalin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.atomic.AtomicReference;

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

    @ParameterizedTest
    @ValueSource(strings = {"localhost", "127.0.0.1", "0.0.0.0"})
    void registersWithConsulAndStopsListeningWhenRegistrationIsRejected(String host) throws Exception {
        AtomicReference<String> body = new AtomicReference<>();
        AtomicReference<String> method = new AtomicReference<>();
        AtomicReference<String> contentType = new AtomicReference<>();
        HttpServer consul = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        consul.createContext("/v1/agent/service/register", exchange -> {
            method.set(exchange.getRequestMethod());
            contentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            body.set(new String(exchange.getRequestBody().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
            byte[] error = "unavailable".getBytes(java.nio.charset.StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(503, error.length);
            try (var output = exchange.getResponseBody()) { output.write(error); }
        });
        consul.start();
        try {
            Webservice service = new Webservice("node-test", host, 0,
                    "http://127.0.0.1:" + consul.getAddress().getPort());
            IOException error = assertThrows(IOException.class, service::start);
            assertTrue(error.getMessage().contains("503"));
            assertTrue(error.getMessage().contains("unavailable"));
            assertEquals("PUT", method.get());
            assertEquals("application/json", contentType.get());
            var registration = JsonParser.parseString(body.get()).getAsJsonObject();
            assertEquals("node-test", registration.get("ID").getAsString());
            assertEquals("videogame_service_v1", registration.get("Name").getAsString());
            assertEquals("host.docker.internal", registration.get("Address").getAsString());
            int port = registration.get("Port").getAsInt();
            assertTrue(port > 0);
            var check = registration.getAsJsonObject("Check");
            assertEquals("http://host.docker.internal:" + port + "/health", check.get("HTTP").getAsString());
            assertEquals("5s", check.get("Interval").getAsString());
            assertEquals("2s", check.get("Timeout").getAsString());
            assertEquals("10m", check.get("DeregisterCriticalServiceAfter").getAsString());
            try (ServerSocket released = new ServerSocket()) {
                released.bind(new InetSocketAddress("127.0.0.1", port));
                assertEquals(port, released.getLocalPort());
            }
        } finally { consul.stop(0); }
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
        Javalin app = new Webservice("node-test", "127.0.0.1", 0, null).start();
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
