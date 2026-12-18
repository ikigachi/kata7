package kata7;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class VideogameClientTest {
    private static final URI BASE = URI.create("http://localhost:9000");
    private static final String RESPONSE = "[{\"id\":\"hades\"}]";

    @ParameterizedTest
    @CsvSource({",/api/v1/videogames", "hades,/api/v1/videogames/hades", "stardew-valley,/api/v1/videogames/stardew-valley"})
    void buildsCatalogGetRequestWithTimeout(String id, String path) {
        var request = VideogameClient.request(BASE, id);
        assertEquals(BASE.resolve(path), request.uri());
        assertEquals("GET", request.method());
        assertEquals(Duration.ofSeconds(5), request.timeout().orElseThrow());
        assertTrue(request.bodyPublisher().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "../health", "hades?query", "hades/anything"})
    void rejectsIdsThatAreNotSlugs(String id) {
        assertThrows(IllegalArgumentException.class, () -> VideogameClient.request(BASE, id));
    }

    @Test
    void showsSuccessfulResponseWithNode() throws Exception {
        assertEquals("Node: node-2 | Body: " + RESPONSE, outputFor(200, "node-2"));
    }

    @Test
    void showsUnknownWhenNodeHeaderIsMissing() throws Exception {
        assertEquals("Node: unknown | Body: " + RESPONSE, outputFor(200, null));
    }

    @Test
    void acceptsOtherSuccessfulStatusCodes() throws Exception {
        assertEquals("Node: node-2 | Body: " + RESPONSE, outputFor(201, "node-2"));
    }

    @ParameterizedTest
    @ValueSource(ints = {302, 404, 503})
    void showsHttpErrorStatus(int status) throws Exception {
        assertEquals("HTTP " + status + " | Body: " + RESPONSE, outputFor(status, "node-2"));
    }

    private String outputFor(int status, String node) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/v1/videogames/hades", exchange -> {
            if (node != null) exchange.getResponseHeaders().set("X-Node", node);
            byte[] body = RESPONSE.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, body.length);
            try (var output = exchange.getResponseBody()) { output.write(body); }
        });
        server.start();
        try {
            var buffer = new ByteArrayOutputStream();
            PrintStream original = System.out;
            try (var output = new PrintStream(buffer, true, StandardCharsets.UTF_8)) {
                System.setOut(output);
                Main.main(new String[]{"http://127.0.0.1:" + server.getAddress().getPort(), "hades"});
            } finally { System.setOut(original); }
            return buffer.toString(StandardCharsets.UTF_8).strip();
        } finally { server.stop(0); }
    }
}
