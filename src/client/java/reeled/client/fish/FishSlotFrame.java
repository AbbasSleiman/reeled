package reeled.client.fish;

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
import reeled.fish.FishSpecies;
import reeled.fish.FishSpecies.Rarity;
import reeled.registry.ReeledItems;
import reeled.client.ui.FishFrameGradient;
import reeled.client.ui.RarityGlints;

/** Draws fish rarity frames underneath the inventory icon and its stack count. */
public final class FishSlotFrame implements SimpleSynchronousResourceReloadListener {
    private static final int FRAME_SIZE = 18;
    private static final Identifier RELOAD_ID = new Identifier(Reeled.MOD_ID, "fish_slot_frames");
    private static final FishSlotFrame INSTANCE = new FishSlotFrame();

    private volatile Map<Rarity, Identifier> textures = Map.of();

    private FishSlotFrame() {}

    public static void register() {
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
        FishFrameGradient.drawSlot(context, x - 1, y - 1, FRAME_SIZE, rarity);
        Identifier texture = INSTANCE.textures.get(rarity);
        if (texture != null) {
            context.drawTexture(texture, x - 1, y - 1, 0, 0, FRAME_SIZE, FRAME_SIZE, FRAME_SIZE, FRAME_SIZE);
        }
        if (RarityGlints.animated(rarity)) {
            context.draw(() -> RarityGlints.draw(context, x - 1, y - 1, FRAME_SIZE, FRAME_SIZE, 0, rarity));
        }
    }
}
