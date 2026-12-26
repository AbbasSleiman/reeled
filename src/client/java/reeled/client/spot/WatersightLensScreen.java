package reeled.client.spot;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import reeled.artifact.Artifact;
import reeled.artifact.ArtifactItems;
import reeled.client.ui.ReeledTheme;

/** Client-only, non-pausing lens panel; Screen consumes wheel input before the hotbar sees it. */
final class WatersightLensScreen extends Screen {
    private static final int PANEL_WIDTH = 192, PANEL_HEIGHT = 160, ROWS = 5;
    private static final Identifier PANEL = new Identifier("reeled", "textures/gui/watersight_lens.png");
    private static final Identifier THUMB = new Identifier("reeled", "textures/gui/watersight_lens_thumb.png");
    private int offset;
    private net.minecraft.util.math.BlockPos lastTarget;

    WatersightLensScreen() { super(Text.translatable("item.reeled.watersight_lens")); }

    void resetScroll() { offset = 0; }

    private int maxOffset() { return Math.max(0, WaterInsightClient.lensFish().size() - ROWS); }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void tick() {
        var hit = client.player.raycast(reeled.spot.WaterInsight.REVELATION_REACH, 1, true);
        if (hit instanceof net.minecraft.util.hit.BlockHitResult block) {
            if (!block.getBlockPos().equals(lastTarget)) resetScroll();
            lastTarget = block.getBlockPos();
        }
        offset = Math.min(offset, maxOffset());
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (WaterInsightClient.lensKey().matchesKey(keyCode, scanCode)) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (WaterInsightClient.lensKey().matchesMouse(button)) {
            close();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        offset = Math.max(0, Math.min(maxOffset(), offset - (int) Math.signum(amount)));
        return true;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        // Logical GUI coordinates follow Minecraft's GUI scale. Fit even unusually small windows.
        float scale = Math.min(1f, Math.min(width / (float) PANEL_WIDTH, height / (float) PANEL_HEIGHT));
        context.getMatrices().push();
        context.getMatrices().translate((width - PANEL_WIDTH * scale) / 2, (height - PANEL_HEIGHT * scale) / 2, 0);
        context.getMatrices().scale(scale, scale, 1);
        context.drawTexture(PANEL, 0, 0, 0, 0, PANEL_WIDTH, PANEL_HEIGHT, PANEL_WIDTH, PANEL_HEIGHT);
        context.drawItem(new ItemStack(ArtifactItems.item(Artifact.WATERSIGHT_LENS)), 10, 7);
        var entries = WaterInsightClient.lensFish();
        String count = Text.translatable("water.reeled.lens.count", entries.size()).getString();
        int countX = 180 - textRenderer.getWidth(count);
        context.drawText(textRenderer, textRenderer.trimToWidth(title.getString(), Math.max(0, countX - 36)), 32, 11, ReeledTheme.SOFT_IVORY, false);
        context.drawText(textRenderer, count, countX, 11, ReeledTheme.SOFT_IVORY, false);
        offset = Math.max(0, Math.min(offset, maxOffset()));
        if (entries.isEmpty()) {
            String empty = Text.translatable(WaterInsightClient.lensTargetReady() ? "water.reeled.lens.empty" : "water.reeled.lens.loading").getString();
            context.drawText(textRenderer, textRenderer.trimToWidth(empty, 134), 36, 40, ReeledTheme.SOFT_IVORY, false);
        }
        for (int row = 0; row < ROWS && offset + row < entries.size(); row++) {
            int y = 32 + row * 24;
            var item = Registries.ITEM.get(new Identifier(entries.get(offset + row)));
            context.drawItem(new ItemStack(item), 13, y + 4);
            context.drawText(textRenderer, textRenderer.trimToWidth(item.getName().getString(), 134), 36, y + 8, ReeledTheme.SOFT_IVORY, false);
        }
        if (maxOffset() > 0) {
            int thumbY = 32 + Math.round(100f * offset / maxOffset());
            context.drawTexture(THUMB, 177, thumbY, 0, 0, 6, 20, 6, 20);
        }
        context.getMatrices().pop();
    }
}