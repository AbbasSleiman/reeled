package reeled.item;

import java.util.ArrayList;
import java.util.List;
import reeled.fishing.FishSpecies.Measurements;

/** Keeps inventory math consistent: taking fish always takes the end of the list. */
final class SpecimenBatch {
    private SpecimenBatch() {}

    static List<Measurements> tail(List<Measurements> specimens, int amount) {
        return specimens.subList(specimens.size() - amount, specimens.size());
    }

    static List<Measurements> appendTail(List<Measurements> target, List<Measurements> source, int amount) {
        List<Measurements> combined = new ArrayList<>(target.size() + amount);
        combined.addAll(target);
        combined.addAll(tail(source, amount));
        return combined;
    }

    static List<Measurements> resize(List<Measurements> specimens, int newCount) {
        if (newCount <= specimens.size()) {
            return specimens.subList(0, newCount);
        }

        // Ordinary count growth can clone fish in Creative. Preserve the existing fish and repeat their pattern.
        List<Measurements> resized = new ArrayList<>(newCount);
        resized.addAll(specimens);
        int extra = newCount - specimens.size();
        int first = Math.floorMod(-extra, specimens.size());
        for (int i = 0; i < extra; i++) {
            resized.add(specimens.get((first + i) % specimens.size()));
        }
        return resized;
    }
}
