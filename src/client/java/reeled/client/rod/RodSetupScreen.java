package reeled.client.rod;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import reeled.rod.RodSetupScreenHandler;
import reeled.artifact.Artifact;
import reeled.artifact.ArtifactItems;
import reeled.client.spot.WaterInsightClient;
import reeled.client.ui.ReeledTheme;

/** A restrained setup panel: existing rod art on the left, bait and equipped items on the right. */
final class RodSetupScreen extends HandledScreen<RodSetupScreenHandler> {
    RodSetupScreen(RodSetupScreenHandler menu, PlayerInventory inventory, Text title) { super(menu, inventory, title); }

    /** Keeps vanilla label positions while replacing its fixed gray with readable parchment ink. */
    @Override protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        context.drawText(textRenderer, title, titleX, titleY, ReeledTheme.INK, false);
        context.drawText(textRenderer, playerInventoryTitle, playerInventoryTitleX, playerInventoryTitleY, ReeledTheme.INK, false);
    }

    /** Draws normal inventory behavior plus concise empty-slot guidance. */
    @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context); super.render(context, mouseX, mouseY, delta);
        if (reeled.artifact.ArtifactItems.type(handler.equippedAnomaly()) == reeled.artifact.Artifact.STILLWATER_HOURGLASS)
            WaterInsightClient.drawHourglassCounter(context, x + 156, y + 73, ReeledTheme.INK);
        if (focusedSlot != null && focusedSlot.id == 0) {
            context.drawTooltip(textRenderer, Text.translatable("screen.reeled.bait_slot"), mouseX, mouseY);
        } else {
            drawMouseoverTooltip(context, mouseX, mouseY);
            if (focusedSlot != null && focusedSlot.id >= 1 && focusedSlot.id < 4 && !focusedSlot.hasStack())
                context.drawTooltip(textRenderer, Text.translatable("artifact.reeled.category." +
                        reeled.artifact.Artifact.Category.values()[focusedSlot.id - 1].name().toLowerCase()), mouseX, mouseY);
        }
    }
    /** Uses vanilla-sized slots and subdued teal accents rather than a separate custom inventory flow. */
    @Override protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        context.fill(x, y, x + backgroundWidth, y + backgroundHeight, ReeledTheme.argb(255, ReeledTheme.DEEP_WATER));
        context.fill(x + 2, y + 2, x + backgroundWidth - 2, y + backgroundHeight - 2, ReeledTheme.argb(255, ReeledTheme.AGED_PARCHMENT));
        context.fill(x + 9, y + 19, x + 79, y + 71, ReeledTheme.argb(255, ReeledTheme.PARCHMENT_SHADOW));
        context.getMatrices().push(); context.getMatrices().translate(x + 22, y + 24, 0); context.getMatrices().scale(2.5f, 2.5f, 1);
        context.drawItem(handler.displayRod(), 0, 0); context.getMatrices().pop();
        context.drawText(textRenderer, Text.translatable("screen.reeled.setup.artifacts"), x + 91, y + 43, ReeledTheme.argb(255, ReeledTheme.INK), false);
        for (Slot slot : handler.slots) {
            int left = x + slot.x - 1, top = y + slot.y - 1;
            context.fill(left, top, left + 18, top + 18, ReeledTheme.argb(255, ReeledTheme.SOFT_IVORY));
            context.fill(left, top, left + 17, top + 17, ReeledTheme.argb(255, ReeledTheme.RIVER_WATER));
            context.fill(left + 1, top + 1, left + 17, top + 17, ReeledTheme.argb(255, ReeledTheme.SLOT_BACKGROUND));
            if (slot.id == 0 && !slot.hasStack()) {
                context.setShaderColor((ReeledTheme.INK >> 16 & 255) / 255f,
                        (ReeledTheme.INK >> 8 & 255) / 255f, (ReeledTheme.INK & 255) / 255f, 0.20f);
                context.drawTexture(new net.minecraft.util.Identifier("reeled", "textures/item/bait/fishing_bait.png"),
                        left + 1, top + 1, 0, 0, 16, 16, 16, 16);
                context.setShaderColor(1, 1, 1, 1);
            }
            if (slot.id >= 1 && slot.id <= 3 && !slot.hasStack()) silhouette(context, left + 5, top + 5, slot.id);
        }
    }

    /** Small eye, star, and hourglass silhouettes identify the categories without dominating the slots. */
    private void silhouette(DrawContext context, int sx, int sy, int category) {
        int color = ReeledTheme.argb(255, ReeledTheme.SLOT_SILHOUETTE);
        if (category == 1) {
            context.fill(sx, sy + 2, sx + 8, sy + 6, color);
            context.fill(sx + 2, sy + 1, sx + 6, sy + 7, color);
            context.fill(sx + 3, sy + 3, sx + 5, sy + 5, ReeledTheme.argb(255, ReeledTheme.SLOT_BACKGROUND));
        } else if (category == 2) {
            context.fill(sx + 3, sy, sx + 5, sy + 8, color);
            context.fill(sx, sy + 3, sx + 8, sy + 5, color);
            context.fill(sx + 2, sy + 2, sx + 6, sy + 6, color);
        } else {
            context.fill(sx, sy, sx + 8, sy + 1, color); context.fill(sx, sy + 7, sx + 8, sy + 8, color);
            context.fill(sx + 2, sy + 1, sx + 6, sy + 3, color); context.fill(sx + 3, sy + 3, sx + 5, sy + 5, color);
            context.fill(sx + 2, sy + 5, sx + 6, sy + 7, color);
        }
    }
}
