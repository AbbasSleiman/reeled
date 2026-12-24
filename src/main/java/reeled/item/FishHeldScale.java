package reeled.item;

import reeled.fishing.FishSpecies;
import reeled.fishing.FishSpecies.Measurements;

/** Calculates cosmetic hand scale without changing specimen data or gameplay measurements. */
public final class FishHeldScale {
    private static final float MIN_MEASURED_SCALE = 0.90f, MAX_MEASURED_SCALE = 1.50f;

    private FishHeldScale() {}

    public static float scale(FishSpecies species, Measurements specimen) {
        if (specimen != null) return measuredScale(species, specimen);
        return switch (species.rarity()) {
            case WONDROUS -> 1.30f;
            case LEGENDARY -> 1.25f;
            case MYTHIC -> 1.20f;
            default -> measuredScale(species, specimen);
        };
    }

    private static float measuredScale(FishSpecies species, Measurements specimen) {
        if (specimen == null) return 1.0f;
        // Length and weight contribute equally relative to this species' editable catch ranges.
        float length = fraction(specimen.lengthCm(), species.minLengthCm(), species.maxLengthCm());
        float weight = fraction(specimen.weightGrams(), species.minWeightGrams(), species.maxWeightGrams());
        return MIN_MEASURED_SCALE + (MAX_MEASURED_SCALE - MIN_MEASURED_SCALE) * (length + weight) / 2.0f;
    }

    private static float fraction(int value, int min, int max) {
        if (max <= min) return 0;
        return (float) Math.max(0, Math.min(1, ((double) value - min) / ((double) max - min)));
    }
}
