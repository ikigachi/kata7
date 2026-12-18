package kata7;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.time.Duration;

public class Main {
    public static void main(String[] args) throws InterruptedException, IOException {
        if (args.length > 2) throw new IllegalArgumentException("Usage: java -jar videogame-client-1.0.jar [base-url] [game-id]");
        URI base = URI.create(args.length > 0 ? args[0] : "http://localhost:8080");
        String id = args.length == 2 ? args[1] : null;
        try (HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build()) {
            var response = client.send(VideogameClient.request(base, id), HttpResponse.BodyHandlers.ofString());
            VideogameClient.showResponse(response);
        }
    }
}
