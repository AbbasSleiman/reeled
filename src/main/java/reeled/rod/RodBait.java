package reeled.rod;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import reeled.registry.ReeledItems;
import reeled.fish.FishSpecies;

/** Stores the bait stack in the rod's normal item data so it moves and saves with the rod. */
public final class RodBait {
    private static final String KEY = "reeled:bait";

    private RodBait() {}

    public static boolean accepts(ItemStack stack) {
        return !stack.isEmpty() && ReeledItems.baitType(stack) != null;
    }

    public static ItemStack read(ItemStack rod) {
        NbtCompound tag = rod.getSubNbt(KEY);
        if (tag == null || !tag.contains("Count", NbtElement.BYTE_TYPE)) {
            return ItemStack.EMPTY;
        }
        // Previously loaded insect bait is upgraded in place, including removed Leech/Firefly IDs.
        // Reading does not grant another stack; the next setup edit/catch commits the migrated bait.
        String old = tag.getString("id");
        if (java.util.Set.of("reeled:worm", "reeled:cricket", "reeled:grub", "reeled:leech", "reeled:firefly").contains(old)) {
            int count = tag.getByte("Count");
            return count > 0 && count <= 64 ? new ItemStack(ReeledItems.bait(reeled.fish.FishSpecies.Bait.FISHING), count) : ItemStack.EMPTY;
        }
        ItemStack bait = ItemStack.fromNbt(tag);
        return accepts(bait) && bait.getCount() <= bait.getMaxCount() ? bait : ItemStack.EMPTY;
    }

    public static void write(ItemStack rod, ItemStack bait) {
        if (bait.isEmpty()) {
            rod.removeSubNbt(KEY);
        } else if (accepts(bait) && bait.getCount() <= bait.getMaxCount()) {
            rod.getOrCreateNbt().put(KEY, bait.writeNbt(new NbtCompound()));
        } else {
            throw new IllegalArgumentException("Invalid rod bait");
        }
    }
}
