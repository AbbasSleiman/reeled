package reeled.client;

import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceType;
import net.minecraft.util.Identifier;
import reeled.Reeled;
import reeled.fishing.FishSpecies;
import reeled.fishing.FishSpecies.Rarity;
import reeled.item.ReeledItems;

/** Draws fish rarity frames underneath the inventory icon and its stack count. */
public final class FishSlotFrame implements SimpleSynchronousResourceReloadListener {
    private static final int FRAME_SIZE = 18;
    private static final int ICON_SIZE = 16;
    private static final Identifier RELOAD_ID = new Identifier(Reeled.MOD_ID, "fish_slot_frames");
    private static final FishSlotFrame INSTANCE = new FishSlotFrame();

    private volatile Map<Rarity, Identifier> textures = Map.of();

    private FishSlotFrame() {}

    static void register() {
        ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES).registerReloadListener(INSTANCE);
    }

    @Override
    public Identifier getFabricId() {
        return RELOAD_ID;
    }

    @Override
    public void reload(ResourceManager manager) {
        // Look up optional art once per resource reload so drawing slots only reads a map.
        Map<Rarity, Identifier> available = new EnumMap<>(Rarity.class);
        for (Rarity rarity : Rarity.values()) {
            Identifier texture = new Identifier(Reeled.MOD_ID, "textures/gui/fish_slots/" + rarity.id() + ".png");
            if (manager.getResource(texture).isPresent()) {
                available.put(rarity, texture);
            }
        }
        textures = Map.copyOf(available);
    }

    @SuppressWarnings("deprecation") // DrawContext.draw batches the frame fills in Minecraft 1.20.1.
    public static void draw(DrawContext context, ItemStack stack, int x, int y) {
        if (stack.isEmpty()) {
            return;
        }

        FishSpecies species = ReeledItems.speciesOf(stack.getItem());
        if (species == null) {
            return;
        }

        Rarity rarity = species.rarity();
        Identifier texture = INSTANCE.textures.get(rarity);
        if (texture != null) {
            context.drawTexture(texture, x - 1, y - 1, 0, 0, FRAME_SIZE, FRAME_SIZE, FRAME_SIZE, FRAME_SIZE);
        } else {
            context.draw(() -> drawDefault(context, x, y, rarity));
        }
    }

    private static void drawDefault(DrawContext context, int x, int y, Rarity rarity) {
        // The catalog orders tiers from Common to Wondrous. Increase opacity and corner length in that order.
        int tier = rarity.ordinal();
        int accent = FishRarityColors.color(rarity);
        int outline = (96 + tier * 26) << 24 | accent;
        context.drawBorder(x - 1, y - 1, FRAME_SIZE, FRAME_SIZE, outline);
        if (tier == 0) {
            return;
        }

        int corner = (112 + tier * 23) << 24 | accent;
        int right = x + ICON_SIZE - 1;
        int bottom = y + ICON_SIZE - 1;
        drawCorner(context, x, y, tier, 1, 1, corner);
        drawCorner(context, right, y, tier, -1, 1, corner);
        drawCorner(context, x, bottom, tier, 1, -1, corner);
        drawCorner(context, right, bottom, tier, -1, -1, corner);

        if (tier >= Rarity.LEGENDARY.ordinal()) {
            int middle = x + ICON_SIZE / 2;
            int highlight = 0xFFF9F1FF;
            context.fill(middle - 1, y - 1, middle + 2, y, highlight);
            context.fill(middle - 1, bottom + 1, middle + 2, bottom + 2, highlight);
        }
    }

    private static void drawCorner(DrawContext context, int x, int y, int length,
                                   int horizontal, int vertical, int color) {
        int endX = x + horizontal * (length - 1);
        int endY = y + vertical * (length - 1);
        context.fill(Math.min(x, endX), y, Math.max(x, endX) + 1, y + 1, color);
        if (length > 1) {
            context.fill(x, Math.min(y, endY), x + 1, Math.max(y, endY) + 1, color);
        }
    }
}
