package reeled.journal;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.Test;
import reeled.fishing.FishCatalog;
import reeled.fishing.FishSpecies;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checks page boundaries and that every rarity remains reachable beyond the old 64-entry limit. */
final class FishJournalGridTest {
    @Test
    void sixLargeGridPagesShowEverySpeciesOnceInRarityOrder() {
        var grid = new FishJournalGrid(FishCatalog.SPECIES);
        assertEquals(6, grid.pageCount());
        var entries = new ArrayList<FishSpecies>();
        for (int page = 0; page < grid.pageCount(); page++) {
            assertEquals(page == 5 ? 15 : 16, grid.page(page).size());
            entries.addAll(grid.page(page));
        }
        assertEquals(95, entries.stream().map(FishSpecies::id).distinct().count());
        assertEquals(FishCatalog.SPECIES.stream().sorted(Comparator.comparing(FishSpecies::rarity)).toList(), entries);
        assertTrue(grid.page(5).stream().anyMatch(fish -> fish.id().equals("reeled:the_first_current")));
    }

    @Test
    void arrowsClampAtTheFirstAndLastPages() {
        var grid = new FishJournalGrid(FishCatalog.SPECIES);
        assertEquals(0, grid.clampPage(-1));
        assertEquals(5, grid.clampPage(6));
        assertEquals(grid.page(0), grid.page(Integer.MIN_VALUE));
        assertEquals(grid.page(5), grid.page(Integer.MAX_VALUE));
    }

    @Test
    void exactPageMultiplesAndEmptyRostersHaveNoPhantomPage() {
        var empty = new FishJournalGrid(List.of());
        assertEquals(1, empty.pageCount());
        assertTrue(empty.page(0).isEmpty());
        var full = new FishJournalGrid(FishCatalog.SPECIES.subList(0, 16));
        assertEquals(1, full.pageCount());
        assertEquals(16, full.page(0).size());
        var overflow = new FishJournalGrid(FishCatalog.SPECIES.subList(0, 17));
        assertEquals(2, overflow.pageCount());
        assertEquals(1, overflow.page(1).size());
    }
}
