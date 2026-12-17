package reeled.fishing;

import java.util.Locale;
import java.util.Set;
import java.util.random.RandomGenerator;

/** Defines shared species traits and rolls the measurements of an individual catch. */
public record FishSpecies(String id, Rarity rarity, Set<Habitat> habitats, Bait bait,
                          int minLengthCm, int maxLengthCm, int minWeightGrams, int maxWeightGrams,
                          Food foodOverride) {
    public Measurements rollMeasurements(RandomGenerator random) {
        double size = random.nextDouble();
        // Bias Common catches toward the lower end without removing the largest possible specimens.
        if (rarity == Rarity.COMMON) {
            size = size * size * size;
        }
        int lengthCm = minLengthCm + (int) Math.round((maxLengthCm - minLengthCm) * size);
        // Length and weight share a size roll, with some independent variation in weight.
        double weightFraction = 0.8 * size + 0.2 * random.nextDouble();
        int weightGrams = minWeightGrams + (int) Math.round((maxWeightGrams - minWeightGrams) * weightFraction);
        return new Measurements(lengthCm, weightGrams);
    }

    public enum Rarity {
        COMMON(1800, 64), UNCOMMON(350, 64), RARE(120, 1), EPIC(10, 1),
        LEGENDARY(4, 1), MYTHIC(2, 1), WONDROUS(1, 1);

        private final int catchWeight;
        private final int maxStackSize;

        Rarity(int catchWeight, int maxStackSize) {
            this.catchWeight = catchWeight;
            this.maxStackSize = maxStackSize;
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        public int catchWeight() {
            return catchWeight;
        }

        public int maxStackSize() {
            return maxStackSize;
        }
    }

    public enum Habitat {
        INLAND, RIVER, SWAMP, OCEAN, WARM_OCEAN, DEEP_OCEAN
    }

    public enum Bait {
        WORM
    }

    /** A zero effect duration gives the fish ordinary food behavior. */
    public record Food(int hunger, float saturationModifier, int waterBreathingTicks) {}

    public record Measurements(int lengthCm, int weightGrams) {}
}
