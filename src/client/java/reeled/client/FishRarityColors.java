package reeled.client;

import reeled.fishing.FishSpecies.Rarity;

/** Shares the same rarity colors between slot frames and fish tooltips. */
final class FishRarityColors {
    private FishRarityColors() {}

    static int color(Rarity rarity) {
        return switch (rarity) {
            case COMMON -> 0xD7DCE1;
            case UNCOMMON -> 0x72D18D;
            case RARE -> 0x6DB5FF;
            case EPIC -> 0xCB9BFF;
            case LEGENDARY -> 0xFFC16D;
            case MYTHIC -> 0xFF8BB0;
            case WONDROUS -> 0x7FF4EC;
        };
    }
}
