package reeled.artifact;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;

/** Stores removable equipped items separately from bait and vanilla enchantment NBT. */
public final class RodArtifacts {
    private static final String KEY = "reeled:artifacts";
    private RodArtifacts() {}
    /** Reads only a single item of the correct category, including from older or edited saves. */
    public static ItemStack read(ItemStack rod, Artifact.Category category) {
        NbtCompound data = rod.getSubNbt(KEY);
        if (data == null) return ItemStack.EMPTY;
        ItemStack item = ItemStack.fromNbt(data.getCompound(category.name()));
        Artifact type = ArtifactItems.type(item);
        return type != null && type.category() == category && item.getCount() == 1 ? item : ItemStack.EMPTY;
    }
    /** Commits a removable item only after validating category and stack size. */
    public static void write(ItemStack rod, Artifact.Category category, ItemStack item) {
        Artifact type = ArtifactItems.type(item);
        if (!item.isEmpty() && (type == null || type.category() != category || item.getCount() != 1))
            throw new IllegalArgumentException("Artifact category or count mismatch");
        NbtCompound data = rod.getOrCreateSubNbt(KEY);
        if (item.isEmpty()) data.remove(category.name()); else data.put(category.name(), item.writeNbt(new NbtCompound()));
        if (data.isEmpty()) rod.removeSubNbt(KEY);
    }
    /** Supplies one equipped effect per category to server gameplay and client tooltips. */
    public static Artifact equipped(ItemStack rod, Artifact.Category category) { return ArtifactItems.type(read(rod, category)); }
}
