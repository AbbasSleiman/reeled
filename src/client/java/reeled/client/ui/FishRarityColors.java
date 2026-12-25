package reeled.client.ui;

import reeled.fish.FishSpecies.Rarity;

/** UI-only rarity accents for journal markers, slot tints, tooltips, and landing targets. */
public final class FishRarityColors {
    private FishRarityColors() {}

    /** Returns the Living Waters RGB accent; never use it for particles or existing glints. */
    public static int color(Rarity rarity) {
        return switch (rarity) {
            case COMMON -> 0xB8C3BE;
            case UNCOMMON -> 0x80B77A;
            case RARE -> 0x5BA7D1;
            case EPIC -> 0xB48AD8;
            case LEGENDARY -> 0xE7B65C;
            case MYTHIC -> 0xEB7F86;
            case WONDROUS -> 0x8CE4D4;
        };
    }

    /** Retains the pre-theme effect palette so a UI recolor cannot change particles or item-frame glints. */
    public static int effectColor(Rarity rarity) {
        return switch (rarity) {
            case COMMON -> 0xD7DCE1;
            case UNCOMMON -> 0x72D18D;
            case RARE -> 0x6DB5FF;
            case EPIC -> 0xCB9BFF;
            case LEGENDARY -> 0xFFC16D;
            case MYTHIC -> 0xFF8BB0;
            case WONDROUS -> 0xF34D68;
        };
    }
}
