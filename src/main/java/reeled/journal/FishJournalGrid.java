package reeled.journal;

import java.util.Comparator;
import java.util.List;
import reeled.fishing.FishSpecies;

/** Paginates the client journal index without changing server-owned discoveries or catalog order. */
public final class FishJournalGrid {
    public static final int PAGE_SIZE = 16;
    private final List<FishSpecies> species;

    public FishJournalGrid(List<FishSpecies> species) {
        // Stable sorting keeps the catalog's order inside each rarity, just like the detail leaves.
        this.species = species.stream().sorted(Comparator.comparing(FishSpecies::rarity)).toList();
    }

    public int pageCount() {
        return Math.max(1, (species.size() + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    public int clampPage(int page) {
        return Math.max(0, Math.min(pageCount() - 1, page));
    }

    public List<FishSpecies> page(int page) {
        int start = clampPage(page) * PAGE_SIZE;
        return species.subList(start, Math.min(start + PAGE_SIZE, species.size()));
    }
}
