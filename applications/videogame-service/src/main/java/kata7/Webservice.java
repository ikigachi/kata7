package kata7;

import com.google.gson.Gson;
import io.javalin.Javalin;
import io.javalin.config.JavalinConfig;
import io.javalin.http.Context;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

public final class Webservice {
	private static final String CATALOG_PATH = "/api/v1/videogames";
	private final Gson gson = new Gson();
	private final VideogameCatalog catalog = new VideogameCatalog();
	private final String id;
	private final String host;
	private final int port;
	private final String consul;

	public Webservice(String id, String host, int port, String consul) {
		this.id = id;
		this.host = host;
		this.port = port;
		this.consul = consul;
	}

	public Javalin start() throws IOException, InterruptedException {
		Javalin app = Javalin.create(this::init).start(host, port);
		if (consul == null) return app;
		try {
			register(app.port());
			System.out.println("Registered " + id + " as " + host() + ":" + app.port());
			return app;
		} catch (IOException | InterruptedException | RuntimeException failure) {
			app.stop();
			throw failure;
		}
	}

	void init(JavalinConfig config) {
		config.routes.get(CATALOG_PATH, context -> jsonResponse(context, catalog.all()));
		config.routes.get(CATALOG_PATH + "/{id}", this::videogame);
		config.routes.get("/health", this::health);
	}

	private void health(Context context) {
		context.result("OK");
	}

	private void videogame(Context context) {
		catalog.findById(context.pathParam("id")).ifPresentOrElse(
				game -> jsonResponse(context, game),
				() -> jsonResponse(context.status(404), Map.of("error", "Videogame not found"))
		);
	}

	private void jsonResponse(Context context, Object body) {
		context.header("X-Node", id).contentType("application/json").result(gson.toJson(body));
	}

	private void register(int listeningPort) throws IOException, InterruptedException {
		try (HttpClient client = client()) {
			HttpResponse<String> response = client.send(requestWith(registrationJson(listeningPort)), HttpResponse.BodyHandlers.ofString());
			if (response.statusCode() / 100 != 2) {
				throw new IOException("Consul rejected the registration (HTTP " + response.statusCode() + "): " + response.body());
			}
		}
	}

	private static HttpClient client() {
		return HttpClient.newBuilder()
				.connectTimeout(Duration.ofSeconds(3))
				.build();
	}

	private HttpRequest requestWith(String json) {
		return HttpRequest
				.newBuilder(URI.create(consul).resolve("/v1/agent/service/register"))
				.timeout(Duration.ofSeconds(5))
				.header("Content-Type", "application/json")
				.PUT(HttpRequest.BodyPublishers.ofString(json))
				.build();
	}

	private String host() {
		return isLocalHost() ? "host.docker.internal" : host;
	}

	private boolean isLocalHost() {
		return "localhost".equals(host) ||
			   "127.0.0.1".equals(host) ||
			   "0.0.0.0".equals(host);
	}

	private String registrationJson(int listeningPort) {
		return gson.toJson(Map.of(
				"ID", id,
				"Name", "videogame_service_v1",
				"Address", host(),
				"Port", listeningPort,
				"Check", Map.of(
						"HTTP", "http://" + host() + ":" + listeningPort + "/health",
					"Interval", "5s",
					"Timeout", "2s",
					"DeregisterCriticalServiceAfter", "10m"
				)
		));
	}
}
