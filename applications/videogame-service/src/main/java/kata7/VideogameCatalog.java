package kata7;

import java.util.List;
import java.util.Optional;

final class VideogameCatalog {
    private static final List<Videogame> GAMES = List.of(
            new Videogame("celeste", "Celeste", "Platformer", 2018),
            new Videogame("hades", "Hades", "Roguelike", 2020),
            new Videogame("stardew-valley", "Stardew Valley", "Simulation", 2016)
    );

    List<Videogame> all() {
        return GAMES;
    }

    Optional<Videogame> findById(String id) {
        return GAMES.stream().filter(game -> game.id().equals(id)).findFirst();
    }

    record Videogame(String id, String title, String genre, int releaseYear) {}
}
