package reeled.client.journal;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import reeled.artifact.Artifact;
import reeled.artifact.ArtifactItems;
import reeled.client.ui.ReeledTheme;

/** Simple journal catalog: twelve icons, a selected artifact, and its actual recipe or loot source. */
final class ArtifactJournalPage {
    private int selected;
    private Text hint;

    /** Reuses the book's coordinates and item tooltips without creating another equipment inventory. */
    void render(DrawContext context, TextRenderer font, int mouseX, int mouseY) {
        hint = null;
        context.drawText(font, Text.translatable("journal.reeled.artifacts"), 27, 19, ReeledTheme.RIVER_TEXT, false);
        Artifact[] entries = Artifact.values();
        for (int i = 0; i < entries.length; i++) {
            int x = 31 + i / 4 * 34, y = 43 + i % 4 * 30;
            context.fill(x, y, x + 24, y + 24, i == selected ? ReeledTheme.argb(255, ReeledTheme.SHALLOW_WATER) : ReeledTheme.argb(0x40, ReeledTheme.DRIFTWOOD));
            context.drawItem(new ItemStack(ArtifactItems.item(entries[i])), x + 4, y + 4);
            if (inside(mouseX, mouseY, x, y)) hint = ArtifactItems.item(entries[i]).getName();
        }
        Artifact artifact = entries[selected];
        int y = paragraph(context, font, ArtifactItems.item(artifact).getName(), 166, 18, 120, ReeledTheme.RIVER_TEXT);
        y = paragraph(context, font, Text.translatable("artifact.reeled.category." + artifact.category().name().toLowerCase(java.util.Locale.ROOT)), 166, y + 3, 120, ReeledTheme.INK);
        var tooltip = new java.util.ArrayList<Text>();
        ArtifactItems.item(artifact).appendTooltip(new ItemStack(ArtifactItems.item(artifact)), MinecraftClient.getInstance().world,
                tooltip, net.minecraft.client.item.TooltipContext.Default.BASIC);
        if (tooltip.size() > 1) paragraph(context, font, tooltip.get(1), 166, y + 4, 120, ReeledTheme.INK);
        if (artifact.craftable()) recipe(context, font, artifact, mouseX, mouseY);
        else paragraph(context, font, Text.translatable("journal.reeled.artifact_loot"), 166, 104, 120, ReeledTheme.INK);
    }

    /** Uses synchronized recipes, so a data pack's ingredients are displayed accurately. */
    private void recipe(DrawContext context, TextRenderer font, Artifact artifact, int mouseX, int mouseY) {
        var client = MinecraftClient.getInstance();
        var recipe = client.world.getRecipeManager().get(new Identifier("reeled", "artifacts/" + artifact.id()));
        if (recipe.isEmpty()) {
            paragraph(context, font, Text.translatable("journal.reeled.recipe_unavailable"), 166, 103, 120, ReeledTheme.INK);
            return;
        }
        context.drawText(font, Text.translatable("journal.reeled.shapeless_recipe"), 166, 101, ReeledTheme.RIVER_TEXT, false);
        var ingredients = recipe.get().getIngredients();
        for (int i = 0; i < ingredients.size() && i < 9; i++) {
            var choices = ingredients.get(i).getMatchingStacks();
            if (choices.length == 0) continue;
            ItemStack stack = choices[(int) (client.world.getTime() / 30 % choices.length)];
            int x = 178 + i % 3 * 20, y = 116 + i / 3 * 20;
            context.fill(x, y, x + 18, y + 18, ReeledTheme.argb(0x60, ReeledTheme.RIVER_WATER));
            context.drawItem(stack, x + 1, y + 1);
            if (mouseX >= x && mouseX < x + 18 && mouseY >= y && mouseY < y + 18) hint = stack.getName();
        }
    }

    /** Wraps the selected artifact's short description into its existing book page. */
    private static int paragraph(DrawContext context, TextRenderer font, Text text, int x, int y, int width, int color) {
        for (var line : font.wrapLines(text.copy().styled(style -> style.withColor(color)), width)) { context.drawText(font, line, x, y, color, false); y += 10; }
        return y;
    }
    /** Keeps artifact selection separate from fish-page navigation. */
    boolean click(int mouseX, int mouseY) {
        for (int i = 0; i < Artifact.values().length; i++) {
            if (inside(mouseX, mouseY, 31 + i / 4 * 34, 43 + i % 4 * 30)) { selected = i; return true; }
        }
        return false;
    }
    /** Shares the outer journal's tooltip renderer after its matrix is restored. */
    Text hint() { return hint; }
    /** Matches a visible 24-pixel artifact cell. */
    private static boolean inside(int x, int y, int left, int top) { return x >= left && x < left + 24 && y >= top && y < top + 24; }
}
