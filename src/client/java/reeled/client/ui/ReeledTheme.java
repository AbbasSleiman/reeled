package reeled.client.ui;



/** The Living Waters interface palette. RGB anchors stay separate from each draw call's opacity. */
public final class ReeledTheme {
    public static final int DEEP_WATER = 0x173A45;
    public static final int RIVER_WATER = 0x2F6B72;
    public static final int SHALLOW_WATER = 0x70B6AE;
    public static final int DRIFTWOOD = 0x6B4D37;
    public static final int AGED_PARCHMENT = 0xE3D5B4;
    public static final int SUNLIT_BRASS = 0xD3A954;
    public static final int SOFT_IVORY = 0xF3EBD8;
    public static final int MIST_GRAY = 0xB5C7C2;
    public static final int INK = 0x243638;
    public static final int REED_GREEN = 0x7FA875;
    public static final int AMBER = 0xE4A653;
    public static final int CORAL_RED = 0xD76A5B;

    // Darker teal remains readable on parchment; subtle material ramps serve existing shaded panels.
    public static final int RIVER_TEXT = mix(RIVER_WATER, INK, 0.35f);
    public static final int WATER_SHADOW = mix(DEEP_WATER, INK, 0.45f);
    public static final int PARCHMENT_SHADOW = mix(AGED_PARCHMENT, DRIFTWOOD, 0.16f);
    public static final int SLOT_BACKGROUND = mix(AGED_PARCHMENT, RIVER_WATER, 0.20f);
    public static final int SLOT_SILHOUETTE = mix(SLOT_BACKGROUND, RIVER_WATER, 0.55f);
    public static final int DANGER_SHADOW = mix(CORAL_RED, DEEP_WATER, 0.55f);
    public static final int DANGER_TEXT = mix(CORAL_RED, SOFT_IVORY, 0.25f);
    public static final int TOOLTIP_HIGHLIGHT = mix(DEEP_WATER, RIVER_WATER, 0.30f);

    private ReeledTheme() {}

    /** Adds the original draw call's 0-255 opacity without changing the supplied RGB hue. */
    public static int argb(int alpha, int rgb) { return (alpha & 255) << 24 | rgb & 0xFFFFFF; }

    /** Derives opaque RGB shades once, rather than duplicating hand-tuned palettes across screens. */
    private static int mix(int first, int second, float fraction) {
        int red = Math.round((first >> 16 & 255) * (1 - fraction) + (second >> 16 & 255) * fraction);
        int green = Math.round((first >> 8 & 255) * (1 - fraction) + (second >> 8 & 255) * fraction);
        int blue = Math.round((first & 255) * (1 - fraction) + (second & 255) * fraction);
        return red << 16 | green << 8 | blue;
    }
}
