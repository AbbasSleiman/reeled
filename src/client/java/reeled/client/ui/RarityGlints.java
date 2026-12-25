package reeled.client.ui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Util;
import reeled.fish.FishSpecies.Rarity;

/** Draws the upper rarity glints around a frame without covering its contents. */
public final class RarityGlints {
    private static final int LEGENDARY_HIGHLIGHT = 0xFFF4BB;
    private static final int WONDROUS_HIGHLIGHT = 0xFFD1A0;

    private RarityGlints() {}

    public static boolean animated(Rarity rarity) {
        return rarity == Rarity.LEGENDARY || rarity == Rarity.MYTHIC || rarity == Rarity.WONDROUS;
    }

    public static void draw(DrawContext context, int x, int y, int width, int height, int z, Rarity rarity) {
        boolean wondrous = rarity == Rarity.WONDROUS;
        int count = wondrous ? 4 : 2;
        int tailLength = wondrous ? 5 : 3;
        int periodMs = wondrous ? 1650 : 2200;
        int perimeter = 2 * (width + height) - 4;
        int position = (int) ((Util.getMeasuringTimeMs() % periodMs) * perimeter / periodMs);

        for (int i = 0; i < count; i++) {
            int direction = wondrous && i % 2 == 1 ? -1 : 1;
            int head = direction * position + i * perimeter / count;
            for (int tail = tailLength - 1; tail >= 0; tail--) {
                int color = tail == 0
                        ? 0xFF000000 | (wondrous ? WONDROUS_HIGHLIGHT : LEGENDARY_HIGHLIGHT)
                        : (208 - 32 * tail) << 24 | FishRarityColors.effectColor(rarity);
                pixel(context, x, y, width, height, z,
                        Math.floorMod(head - direction * tail, perimeter), color);
            }
        }
    }

    private static void pixel(DrawContext context, int x, int y, int width, int height, int z, int step, int color) {
        int edgeX = width - 1;
        int edgeY = height - 1;
        if (step < edgeX) {
            x += step;
        } else if (step < edgeX + edgeY) {
            x += edgeX;
            y += step - edgeX;
        } else if (step < 2 * edgeX + edgeY) {
            x += 2 * edgeX + edgeY - step;
            y += edgeY;
        } else {
            y += 2 * (edgeX + edgeY) - step;
        }
        context.fill(x, y, x + 1, y + 1, z, color);
    }
}
