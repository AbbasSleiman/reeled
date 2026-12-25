package reeled.client.journal;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import reeled.fish.FishCatalog;
import reeled.fish.FishSpecies;
import reeled.fish.FishSpecies.Bait;
import reeled.registry.ReeledItems;
import reeled.fish.FishSpecies.Rarity;
import reeled.journal.FishJournal;
import reeled.journal.FishJournalGrid;
import reeled.client.fish.FishTooltip;
import reeled.client.ui.FishRarityColors;
import reeled.client.ui.RarityGlints;
import reeled.client.ui.ReeledTheme;

/** Each species has one entry, under its rarity. A tier can span several leaves. */
public final class FishJournalScreen extends Screen {
    private static final Identifier BOOK = new Identifier("reeled", "textures/gui/journal_book.png");
    private static final Identifier ART = new Identifier("reeled", "textures/gui/journal_details.png");
    private static final int GRID_PREVIOUS = -2, GRID_NEXT = -3;
    private record Leaf(Rarity rarity, List<FishSpecies> fish) {}
    private final List<Leaf> leaves = new ArrayList<>();
    private final Map<String, FishJournal.Record> records;
    private final Map<Rarity, Integer> speciesCounts = new EnumMap<>(Rarity.class);
    private final FishJournalGrid grid = new FishJournalGrid(FishCatalog.SPECIES);
    private final Map<String, Integer> detailSpreads = new HashMap<>();
    private int gridPage;
    private enum Tab { FISH, BAIT, ARTIFACTS }
    private Tab journalTab = Tab.FISH;
    private final ArtifactJournalPage artifactPage = new ArtifactJournalPage();
    private record SpriteSize(int width, int height) {}
    private final Map<Identifier, SpriteSize> staticTextures = new HashMap<>();
    private int spread;
    private int hover = -1;
    private Text hint;

    public FishJournalScreen(Map<String, FishJournal.Record> records) {
        super(Text.translatable("journal.reeled.title"));
        this.records = records;
        // Rarity order runs from Common to Wondrous. Keep catalog order within each tier.
        for (Rarity rarity : Rarity.values()) {
            var fish = FishCatalog.SPECIES.stream().filter(species -> species.rarity() == rarity).toList();
            speciesCounts.put(rarity, fish.size());
            for (int i = 0; i < fish.size(); i += 2) {
                var entries = fish.subList(i, Math.min(i + 2, fish.size()));
                int targetSpread = 1 + leaves.size() / 2;
                entries.forEach(species -> detailSpreads.put(species.id(), targetSpread));
                leaves.add(new Leaf(rarity, entries));
            }
        }
    }

    private int last() { return (leaves.size() + 1) / 2; }

    private void art(DrawContext ctx, int x, int y, int u, int v, int w, int h) {
        ctx.drawTexture(ART, x, y, u, v, w, h, 256, 128);
    }

    private void label(DrawContext ctx, Text text, int x, int y, int maxWidth, int color) {
        int width = textRenderer.getWidth(text);
        float scale = Math.min(1f, (float) maxWidth / Math.max(1, width));
        var m = ctx.getMatrices();
        m.push();
        m.translate(x, y, 0);
        m.scale(scale, scale, 1);
        ctx.drawText(textRenderer, text, -width / 2, 0, color, false);
        m.pop();
    }

    private void heading(DrawContext ctx, int x, Text text, boolean rust) {
        art(ctx, x - 62, 13, 104, rust ? 22 : 0, 124, 19);
        label(ctx, text, x, 19, 90, ReeledTheme.SOFT_IVORY);
    }

    private Text rarityName(Rarity rarity) {
        return Text.translatable("fish.reeled.rarity." + rarity.id());
    }

    private boolean found(FishSpecies fish) {
        return records.containsKey(fish.id()) && records.get(fish.id()).count() > 0;
    }

    private Text name(FishSpecies fish) {
        return found(fish) ? Registries.ITEM.get(new Identifier(fish.id())).getName()
                : Text.translatable("journal.reeled.undiscovered");
    }

    private void specimen(DrawContext ctx, FishSpecies fish, int x, int y, int scale) {
        int size = 24 * scale;
        boolean known = found(fish);
        art(ctx, x, y, known ? 0 : size, scale == 1 ? 50 : 0, size, size);
        Identifier id = new Identifier(fish.id());
        String prefix = id.getNamespace().equals("reeled")
                ? (fish.foodOverride() == null ? "fish/special/" : "fish/raw/raw_") : "";
        Identifier texture = new Identifier(id.getNamespace(), "textures/item/" + prefix + id.getPath() + ".png");
        var m = ctx.getMatrices();
        m.push();
        m.translate(x + 4 * scale, y + 4 * scale, 0);
        m.scale(scale, scale, 1);
        if (known && RarityGlints.animated(fish.rarity())) {
            // Use the same animated atlas sprite as the inventory item.
            ctx.drawItem(new ItemStack(Registries.ITEM.get(id)), 0, 0);
        } else {
            // Undiscovered fish use the static source texture for a steady silhouette.
            if (!known) ctx.setShaderColor(0, 0, 0, 1);
            SpriteSize dimensions = staticTextures.computeIfAbsent(texture, this::textureSize);
            if (dimensions.width() > 0) {
                // Scale the whole source sprite: upper tiers use 32px art, starter fish use 16px.
                ctx.drawTexture(texture, 0, 0, 16, 16, 0, 0,
                        dimensions.width(), dimensions.height(), dimensions.width(), dimensions.height());
            } else {
                // A shared texture comes from the item model when the species has no dedicated sprite.
                var sprite = client.getItemRenderer().getModel(new ItemStack(Registries.ITEM.get(id)), null, null, 0)
                        .getParticleSprite();
                ctx.drawSprite(0, 0, 0, 16, 16, sprite);
            }
            if (!known) ctx.setShaderColor(1, 1, 1, 1);
        }
        m.pop();
    }

    private SpriteSize textureSize(Identifier texture) {
        var resource = client.getResourceManager().getResource(texture);
        if (resource.isPresent()) {
            try (var input = resource.get().getInputStream(); var image = NativeImage.read(input)) {
                return new SpriteSize(image.getWidth(), image.getHeight());
            } catch (IOException exception) {
                // An unreadable or absent silhouette can still use the item's atlas sprite.
            }
        }
        return new SpriteSize(0, 0);
    }

    private boolean link(int mx, int my, int x, int y, int w, int h, int target) {
        if (!contains(mx, my, x, y, w, h)) return false;
        hover = target;
        return true;
    }

    private static boolean contains(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private Text habitatHint(FishSpecies fish) {
        return Text.translatable("journal.reeled.found_in", FishTooltip.habitatList(fish));
    }

    private void overview(DrawContext ctx, int mx, int my) {
        heading(ctx, 81, title, false);
        heading(ctx, 227, Text.translatable("journal.reeled.rarities"), true);
        // Four by four large cells; arrows update only this grid, retaining the book's detail navigation.
        int columns = 4;
        int cellSize = 24;
        int pitch = 28;
        int slot = 0;
        for (FishSpecies species : grid.page(gridPage)) {
            int x = 26 + pitch * (slot % columns), y = 35 + pitch * (slot / columns);
            if (link(mx, my, x, y, cellSize, cellSize, detailSpreads.get(species.id()))) {
                ctx.fill(x - 1, y - 1, x + cellSize + 1, y + cellSize + 1, ReeledTheme.argb(255, ReeledTheme.SHALLOW_WATER));
                hint = found(species) ? name(species) : habitatHint(species);
            }
            var matrices = ctx.getMatrices();
            matrices.push();
            matrices.translate(x, y, 0);
            matrices.scale(cellSize / 24f, cellSize / 24f, 1);
            specimen(ctx, species, 0, 0, 1);
            matrices.pop();
            slot++;
        }
        if (gridPage > 0) {
            boolean back = link(mx, my, 22, 169, 24, 16, GRID_PREVIOUS);
            art(ctx, 22, 169, 54, back ? 70 : 50, 24, 16);
        }
        if (gridPage + 1 < grid.pageCount()) {
            boolean next = link(mx, my, 111, 169, 24, 16, GRID_NEXT);
            art(ctx, 111, 169, 80, next ? 70 : 50, 24, 16);
        }
        label(ctx, Text.translatable("journal.reeled.grid_page", gridPage + 1, grid.pageCount()),
                81, 173, 59, ReeledTheme.INK);
        var fish = FishCatalog.SPECIES;
        label(ctx, Text.translatable("journal.reeled.progress", fish.stream().filter(this::found).count(), fish.size()),
                81, 149, 110, ReeledTheme.RIVER_TEXT);
        int y = 36;
        int firstLeaf = 0;
        for (Rarity rarity : Rarity.values()) {
            int count = speciesCounts.get(rarity);
            boolean focus = count > 0 && link(mx, my, 169, y - 2, 116, 14, 1 + firstLeaf / 2);
            firstLeaf += (count + 1) / 2;
            if (focus) ctx.fill(169, y - 2, 285, y + 10, ReeledTheme.argb(255, ReeledTheme.SHALLOW_WATER));
            ctx.fill(174, y + 2, 180, y + 8, 0xff000000 | FishRarityColors.color(rarity));
            label(ctx, rarityName(rarity), 227, y, 84, focus ? ReeledTheme.RIVER_TEXT : ReeledTheme.INK);
            label(ctx, Text.literal(String.valueOf(count)), 277, y, 14, ReeledTheme.INK);
            y += 14;
        }
    }

    /** The bait section contains only Fishing Bait, with no insect list or crafting instructions. */
    private void baits(DrawContext ctx) {
        heading(ctx, 81, ReeledItems.bait(Bait.FISHING).getName(), false);
        var matrix = ctx.getMatrices(); matrix.push(); matrix.translate(57, 53, 0); matrix.scale(3, 3, 1);
        ctx.drawItem(new ItemStack(ReeledItems.bait(Bait.FISHING)), 0, 0); matrix.pop();
        label(ctx, Text.translatable("bait.reeled.plain"), 227, 58, 112, ReeledTheme.INK);
        label(ctx, Text.translatable("bait.reeled.all_waters"), 227, 80, 112, ReeledTheme.INK);
    }
    private void tab(DrawContext ctx, int x, int mx, int my, String key, boolean selected) {
        boolean hovered = contains(mx, my, x, 190, 54, 14);
        ctx.fill(x, 190, x + 54, 204, selected ? ReeledTheme.argb(255, ReeledTheme.RIVER_WATER) : hovered ? ReeledTheme.argb(255, ReeledTheme.SHALLOW_WATER) : ReeledTheme.argb(255, ReeledTheme.PARCHMENT_SHADOW));
        label(ctx, Text.translatable(key), x + 27, 193, 48, selected ? ReeledTheme.SOFT_IVORY : ReeledTheme.INK);
    }

    private void leaf(DrawContext ctx, int index, int x, int mx, int my) {
        if (index >= leaves.size()) return;
        Leaf page = leaves.get(index);
        heading(ctx, x, rarityName(page.rarity()).copy().styled(style -> style.withColor(FishRarityColors.color(page.rarity()))), false);
        for (int i = 0; i < page.fish().size(); i++) {
            FishSpecies fish = page.fish().get(i);
            int y = 39 + i * 63;
            specimen(ctx, fish, x - 59, y, 2);
            label(ctx, name(fish), x + 25, y + 2, 68, ReeledTheme.RIVER_TEXT);
            ctx.fill(x - 6, y + 13, x + 57, y + 14, ReeledTheme.argb(255, ReeledTheme.SUNLIT_BRASS));
            if (found(fish)) {
                var r = records.get(fish.id());
                label(ctx, Text.translatable("journal.reeled.count", r.count()), x + 25, y + 17, 67, ReeledTheme.INK);
                label(ctx, Text.translatable("journal.reeled.longest", decimal(r.longestCm(), 100)), x + 25, y + 28, 67, ReeledTheme.INK);
                label(ctx, Text.translatable("journal.reeled.heaviest", decimal(r.heaviestGrams(), 1000)), x + 25, y + 39, 67, ReeledTheme.INK);
            } else {
                label(ctx, Text.literal("?"), x + 25, y + 26, 65, ReeledTheme.INK);
                if (contains(mx, my, x - 59, y, 48, 48)) {
                    hint = habitatHint(fish);
                }
            }
        }
        label(ctx, Text.literal(String.valueOf(index + 1)), x, 173, 30, ReeledTheme.INK);
    }

    private static String decimal(int value, int divisor) {
        return String.format(Locale.ROOT, "%.2f", (double) value / divisor);
    }

    @Override public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx);
        int x = (width - 308) / 2, y = (height - 212) / 2;
        int mx = mouseX - x, my = mouseY - y;
        hover = -1;
        hint = null;
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x, y, 0);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        ctx.drawTexture(BOOK, 0, 0, 0, 0, 308, 212, 308, 212);
        if (journalTab == Tab.BAIT) {
            baits(ctx);
        } else if (journalTab == Tab.ARTIFACTS) {
            artifactPage.render(ctx, textRenderer, mx, my);
            hint = artifactPage.hint();
        } else if (spread == 0) {
            overview(ctx, mx, my);
        } else {
            leaf(ctx, spread * 2 - 2, 81, mx, my);
            leaf(ctx, spread * 2 - 1, 227, mx, my);
            boolean back = link(mx, my, 22, 169, 24, 16, spread - 1);
            art(ctx, 22, 169, 54, back ? 70 : 50, 24, 16);
            boolean home = link(mx, my, 111, 169, 23, 16, 0);
            art(ctx, 111, 169, home ? 134 : 108, 50, 23, 16);
        }
        if (journalTab == Tab.FISH && spread > 0 && spread < last()) {
            boolean next = link(mx, my, 262, 169, 24, 16, spread + 1);
            art(ctx, 262, 169, 80, next ? 70 : 50, 24, 16);
        }
        tab(ctx, 26, mx, my, "journal.reeled.fish_tab", journalTab == Tab.FISH);
        tab(ctx, 83, mx, my, "journal.reeled.baits", journalTab == Tab.BAIT);
        tab(ctx, 140, mx, my, "journal.reeled.artifacts", journalTab == Tab.ARTIFACTS);
        ctx.getMatrices().pop();
        if (hint != null) {
            ctx.drawOrderedTooltip(textRenderer, textRenderer.wrapLines(hint, 180), mouseX, mouseY);
        }
    }

    private void turn(int target) {
        spread = Math.max(0, Math.min(last(), target));
        hover = -1;
    }

    private void turnGrid(int target) {
        gridPage = grid.clampPage(target);
        hover = -1;
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        int mx = (int) x - (width - 308) / 2;
        int my = (int) y - (height - 212) / 2;
        if (button == 0 && (contains(mx, my, 26, 190, 54, 14) || contains(mx, my, 83, 190, 54, 14) || contains(mx, my, 140, 190, 54, 14))) {
            journalTab = mx >= 140 ? Tab.ARTIFACTS : mx >= 83 ? Tab.BAIT : Tab.FISH;
            hover = -1;
            return true;
        }
        if (button == 0 && journalTab == Tab.ARTIFACTS && artifactPage.click(mx, my)) return true;
        if (button == 0 && journalTab == Tab.FISH && spread == 0 && (hover == GRID_PREVIOUS || hover == GRID_NEXT)) {
            turnGrid(gridPage + (hover == GRID_PREVIOUS ? -1 : 1));
            return true;
        }
        if (button == 0 && journalTab == Tab.FISH && hover >= 0) {
            turn(hover);
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_B) {
            journalTab = journalTab == Tab.BAIT ? Tab.FISH : Tab.BAIT;
            hover = -1;
            return true;
        }
        if (journalTab != Tab.FISH && key != GLFW.GLFW_KEY_HOME) {
            return super.keyPressed(key, scan, modifiers);
        }
        if (key == GLFW.GLFW_KEY_HOME) {
            journalTab = Tab.FISH;
        }
        switch (key) {
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_PAGE_UP -> {
                if (spread == 0) turnGrid(gridPage - 1); else turn(spread - 1);
            }
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_PAGE_DOWN -> {
                if (spread == 0) turnGrid(gridPage + 1); else turn(spread + 1);
            }
            case GLFW.GLFW_KEY_HOME -> {
                turn(0);
                turnGrid(0);
            }
            default -> { return super.keyPressed(key, scan, modifiers); }
        }
        return true;
    }

    @Override public boolean shouldPause() { return false; }
}
