package reeled.rod;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import reeled.item.ReeledItems;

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
