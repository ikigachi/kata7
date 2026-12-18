package kata7;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class VideogameCatalogTest {
    private final VideogameCatalog catalog = new VideogameCatalog();

    @Test
    void listsGamesInCatalogOrder() {
        assertEquals(List.of("celeste", "hades", "stardew-valley"),
                catalog.all().stream().map(VideogameCatalog.Videogame::id).toList());
    }

    @Test
    void findsGameById() {
        assertEquals(new VideogameCatalog.Videogame("hades", "Hades", "Roguelike", 2020),
                catalog.findById("hades").orElseThrow());
        assertTrue(catalog.findById("missing").isEmpty());
    }
}
