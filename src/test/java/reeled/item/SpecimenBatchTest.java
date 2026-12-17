package reeled.item;

import java.util.List;
import org.junit.jupiter.api.Test;
import reeled.fishing.FishSpecies.Measurements;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Exercises specimen conservation independently of Minecraft's inventory UI. */
final class SpecimenBatchTest {
    private final Measurements shortFish = new Measurements(4, 5);
    private final Measurements mediumFish = new Measurements(7, 12);
    private final Measurements longFish = new Measurements(10, 18);
    private final Measurements heavyFish = new Measurements(11, 22);

    @Test
    void partialTransferAndSplitConserveEverySpecimen() {
        List<Measurements> source = List.of(shortFish, mediumFish, longFish);
        List<Measurements> destination = List.of(heavyFish);

        List<Measurements> combined = SpecimenBatch.appendTail(destination, source, 2);
        List<Measurements> remaining = SpecimenBatch.resize(source, 1);
        assertEquals(List.of(heavyFish, mediumFish, longFish), combined);
        assertEquals(List.of(shortFish), remaining);
        assertEquals(List.of(longFish), SpecimenBatch.tail(combined, 1));
        assertEquals(List.of(heavyFish, mediumFish), SpecimenBatch.resize(combined, 2));
    }

    @Test
    void countIncreaseCanCopyTheTailWithoutReplacingExistingSpecimens() {
        List<Measurements> batch = List.of(shortFish, mediumFish, longFish);
        assertEquals(List.of(shortFish, mediumFish, longFish, mediumFish, longFish),
                SpecimenBatch.resize(batch, 5));
    }
}
