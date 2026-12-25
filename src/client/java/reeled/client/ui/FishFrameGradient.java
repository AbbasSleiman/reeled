package reeled.client.ui;

import net.minecraft.client.gui.DrawContext;
import reeled.fish.FishSpecies.Rarity;

/** Layers a rarity tint that fades into the UI underneath it. */
public final class FishFrameGradient {
    private FishFrameGradient() {}

    public static void drawSlot(DrawContext context, int x, int y, int size, Rarity rarity) {
        tint(context, x, y, size, size, 0, rarity, 116 + 8 * rarity.ordinal());
    }

    private static void tint(DrawContext context, int x, int y, int width, int height, int z,
                             Rarity rarity, int opacity) {
        int accent = FishRarityColors.color(rarity);
        // Keep the hue at both endpoints and fade only its alpha.
        context.fillGradient(x, y, x + width, y + height, z, (opacity << 24) | accent, accent);
    }
}
