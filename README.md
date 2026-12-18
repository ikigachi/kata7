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

## Load test

With Python 3.11 or later, create a virtual environment and install Locust. Run the script from the repository root with port 8080 available.

```bash
mvn clean verify
python3 -m venv .venv
source .venv/bin/activate
python -m pip install -r devops/locust/requirements.txt
bash devops/run-load-test.sh
```

The script starts the service, waits for `/health` to respond, and simulates 25 users at a rate of five new users per second for 30 seconds. Locust requests the catalog and individual games. The run fails if any request fails, if no requests are recorded, or if the 95th percentile response time exceeds 500 ms. The HTML report, CSV statistics, and service log are saved in `target/locust/`.

If port 8080 is busy, run `KATA7_PORT=8090 bash devops/run-load-test.sh`.

GitHub Actions runs the load test after the tests and coverage check pass. Download the reports from the workflow run as `jacoco-coverage` and `locust-load-test`.

## Kata branches

| Branch | What it demonstrates |
| --- | --- |
| `master` | Videogame catalog, client, and JUnit tests. |
| `codex/coverage-version` | Coverage verification and an automatic build failure below 80%. |
| `codex/load-version` | Locust load testing with coverage and load reports in GitHub Actions. |
