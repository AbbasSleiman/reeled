package reeled.artifact;

import java.util.EnumMap;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.world.World;
import java.util.List;

/** Registers non-stackable equipment items; none are enchantments or permanent rod upgrades. */
public final class ArtifactItems {
    private static final EnumMap<Artifact, Item> ITEMS = new EnumMap<>(Artifact.class);
    private ArtifactItems() {}
    /** Registers the fixed twelve-item catalog once during common initialization. */
    public static void register(List<Item> equipment) {
        for (Artifact artifact : Artifact.values()) {
            Item item = Registry.register(Registries.ITEM, new Identifier("reeled", artifact.id()),
                    new Item(new Item.Settings().maxCount(1)) {
                        /** Explains both category and effect without hiding it behind enchantment styling. */
                        @Override public void appendTooltip(ItemStack stack, World world, List<Text> lines, TooltipContext context) {
                            lines.add(Text.translatable("artifact.reeled.category." + artifact.category().name().toLowerCase()).formatted(Formatting.GRAY));
                            lines.add(Text.translatable("artifact.reeled." + artifact.id() + ".effect", arguments(artifact)).formatted(Formatting.DARK_AQUA));
                        }
                    });
            ITEMS.put(artifact, item);
            equipment.add(item);
        }
    }
    /** Returns the registered equipment item for rewards and recipes. */
    public static Item item(Artifact artifact) { return ITEMS.get(artifact); }
    /** Rejects arbitrary NBT, unrelated items, and empty stacks. */
    public static Artifact type(ItemStack stack) {
        if (stack.isEmpty()) return null;
        for (var entry : ITEMS.entrySet()) if (stack.isOf(entry.getValue())) return entry.getKey();
        return null;
    }
    /** Keeps displayed tuning numbers tied to their gameplay constants. */
    private static Object[] arguments(Artifact artifact) {
        return switch (artifact) {
            case GILDED_SCALE -> new Object[]{ArtifactBalance.GILDED_PERCENT};
            case STARFALL_BEAD -> new Object[]{ArtifactBalance.STARFALL_PERCENT};
            case FORTUNE_KNOT -> new Object[]{ArtifactBalance.KNOT_STEP_PERCENT, ArtifactBalance.KNOT_CAP_PERCENT};
            case NIGHTGLASS_CHARM -> new Object[]{ArtifactBalance.NIGHT_PERCENT};
            case TWIN_CURRENT_IDOL -> new Object[]{(int) (ArtifactBalance.TWIN_CHANCE * 100)};
            case STILLWATER_HOURGLASS -> new Object[]{ArtifactBalance.HOURGLASS_COOLDOWN / 1200};
            case SECOND_CHANCE_TOKEN -> new Object[]{ArtifactBalance.SECOND_CHANCE_COOLDOWN / 1200};
            case BORROWED_MOMENT -> new Object[]{ArtifactBalance.BORROWED_PAUSE_TICKS / 20, ArtifactBalance.BORROWED_COOLDOWN / 20};
            default -> new Object[0];
        };
    }
}
