package kata7;

import com.google.gson.Gson;
import io.javalin.Javalin;
import io.javalin.config.JavalinConfig;
import io.javalin.http.Context;

import java.util.Map;

public final class Webservice {
	private static final String CATALOG_PATH = "/api/v1/videogames";
	private final Gson gson = new Gson();
	private final VideogameCatalog catalog = new VideogameCatalog();
	private final String id;
	private final String host;
	private final int port;

	public Webservice(String id, String host, int port) {
		this.id = id;
		this.host = host;
		this.port = port;
	}

	public Javalin start() {
		return Javalin.create(this::init).start(host, port);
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

}
