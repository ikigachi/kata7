# Kata 7 · Videogame catalog

The application includes a Javalin HTTP service and a Java client. The in-memory catalog contains Celeste, Hades, and Stardew Valley.

## Run locally

With Java 25 or later and Maven, run the tests and build both JARs from the repository root.

```bash
mvn clean verify
java -jar applications/videogame-service/target/videogame-service-1.0.jar local 127.0.0.1 8080
```

In another terminal, request the full catalog or look up a game by ID.

```bash
java -jar applications/videogame-client/target/videogame-client-1.0.jar
java -jar applications/videogame-client/target/videogame-client-1.0.jar http://127.0.0.1:8080 hades
```

| Route | Response |
| --- | --- |
| `GET /health` | `200 OK` when the service is ready. |
| `GET /api/v1/videogames` | `200` with the catalog as JSON. |
| `GET /api/v1/videogames/{id}` | `200` with the game or `404` with a JSON error. |

The service accepts a Consul URL as its fourth argument to register the node.

## Coverage

`mvn clean verify` runs the tests with JaCoCo and requires **80% line coverage in each module**. GitHub Actions runs the same command on pushes and pull requests. Each module's report is available at `target/site/jacoco/index.html` and can be downloaded from the workflow run.

To check that the threshold works, run only the catalog tests. The service build should fail because coverage is below the threshold.

```bash
mvn -pl applications/videogame-service -Dtest=VideogameCatalogTest clean verify
```
