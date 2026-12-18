package kata7;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class VideogameClient {
    private static final String CATALOG_PATH = "/api/v1/videogames";

    static void showResponse(HttpResponse<String> response) {
        if (response.statusCode() / 100 != 2) System.out.println("HTTP " + response.statusCode() + " | Body: " + response.body());
        else {
            String node = response.headers().firstValue("X-Node").orElse("unknown");
            System.out.println("Node: " + node + " | Body: " + response.body());
        }
    }

    static HttpRequest request(URI base, String id) {
        if (id != null && !id.matches("[a-z0-9]+(?:-[a-z0-9]+)*")) {
            throw new IllegalArgumentException("Invalid videogame ID: " + id);
        }
        String path = id == null ? CATALOG_PATH : CATALOG_PATH + "/" + id;
        return HttpRequest.newBuilder(base.resolve(path))
                .timeout(Duration.ofSeconds(5))
                .GET()
                .build();
    }
}
