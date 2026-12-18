import logging
from random import choice

from locust import HttpUser, between, events, task


CATALOG = "/api/v1/videogames"
GAME_IDS = ("celeste", "hades", "stardew-valley")
MAX_P95_MS = 500


class CatalogUser(HttpUser):
    wait_time = between(0.1, 0.3)

    @task
    def list_games(self):
        with self.client.get(CATALOG, catch_response=True, timeout=5) as response:
            try:
                games = response.json()
            except ValueError:
                response.failure("Expected a JSON catalog")
                return
            if response.status_code != 200 or not isinstance(games, list) or not games:
                response.failure("Expected HTTP 200 with a non-empty catalog")

    @task(2)
    def view_game(self):
        game_id = choice(GAME_IDS)
        with self.client.get(
            f"{CATALOG}/{game_id}", name=f"{CATALOG}/{{id}}", catch_response=True, timeout=5
        ) as response:
            try:
                game = response.json()
            except ValueError:
                response.failure("Expected a JSON videogame")
                return
            if response.status_code != 200 or not isinstance(game, dict) or game.get("id") != game_id:
                response.failure(f"Expected HTTP 200 with videogame {game_id}")


@events.quitting.add_listener
def check_load_thresholds(environment, **_):
    total = environment.stats.total
    if total.num_requests == 0:
        logging.error("Locust did not send any requests")
        environment.process_exit_code = 1
    elif total.get_response_time_percentile(0.95) > MAX_P95_MS:
        logging.error("The 95th percentile exceeded %s ms", MAX_P95_MS)
        environment.process_exit_code = 1
