package reeled.fish;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import reeled.Reeled;
import reeled.fish.FishSpecies.Measurements;
import reeled.registry.ReeledItems;

/** Owns measured fish NBT and the transfer rules shared by Minecraft inventories. */
public final class FishStacks {
    private static final String LENGTH = "length_cm";
    private static final String WEIGHT = "weight_grams";
    private static final String SPECIMENS = "specimens";
    private static final int FIELDS_PER_SPECIMEN = 2;
    private static final int MAX_SPECIMENS = 64;

    private FishStacks() {}

    public static ItemStack createCatch(Item item, Measurements measurement) {
        ItemStack stack = new ItemStack(item);
        write(stack, List.of(measurement));
        return stack;
    }

    /** Returns a new measured result for the fish that will be consumed from the input stack. */
    public static ItemStack cookedResult(ItemStack raw, ItemStack recipeResult) {
        if (!isFishCooking(raw, recipeResult)) {
            return recipeResult;
        }
        List<Measurements> specimens = measurements(raw, 1);
        if (specimens.isEmpty()) {
            return recipeResult;
        }

        // Vanilla decrements the input from the tail. Copy that fish without editing the shared recipe result.
        ItemStack cooked = recipeResult.copy();
        write(cooked, specimens);
        return cooked;
    }

    public static boolean isFishCooking(ItemStack raw, ItemStack result) {
        return ReeledItems.isCookedForm(raw, result);
    }

    /** Reads a catch or an older stack of identical catches without mutating the item. */
    public static List<Measurements> measurements(ItemStack stack) {
        return measurements(stack, MAX_SPECIMENS);
    }

    /** The tail is the next individual removed from a stack; stack count never inflates its visual size. */
    public static Measurements lastMeasurement(ItemStack stack) {
        List<Measurements> values = measurements(stack, 1);
        return values.isEmpty() ? null : values.get(0);
    }

    // Cooking and merge checks can read just the tail rather than decoding a full stack every tick.
    private static List<Measurements> measurements(ItemStack stack, int limit) {
        int count = stack.getCount();
        if (count < 1 || count > MAX_SPECIMENS) {
            return List.of();
        }
        NbtCompound data = stack.getSubNbt(Reeled.MOD_ID);
        if (data == null) {
            return List.of();
        }
        int readCount = Math.min(limit, count);
        if (data.contains(SPECIMENS, NbtElement.INT_ARRAY_TYPE)) {
            int[] specimens = data.getIntArray(SPECIMENS);
            if (specimens.length != count * FIELDS_PER_SPECIMEN) {
                return List.of();
            }
            List<Measurements> values = new ArrayList<>(readCount);
            int offset = (count - readCount) * FIELDS_PER_SPECIMEN;
            for (int i = offset; i < specimens.length; i += FIELDS_PER_SPECIMEN) {
                values.add(new Measurements(specimens[i], specimens[i + 1]));
            }
            return values;
        }
        if (data.contains(LENGTH, NbtElement.INT_TYPE) && data.contains(WEIGHT, NbtElement.INT_TYPE)) {
            return Collections.nCopies(readCount, new Measurements(data.getInt(LENGTH), data.getInt(WEIGHT)));
        }
        return List.of();
    }

    /** Inventory compatibility can ignore measurements. Vanilla equality still sees the full saved data. */
    public static boolean canMergeMeasured(ItemStack first, ItemStack second) {
        if (first.isEmpty() || !first.isOf(second.getItem()) || !first.isStackable() || !second.isStackable()) {
            return false;
        }
        FishSpecies species = ReeledItems.speciesOf(first.getItem());
        return species != null && species.rarity().maxStackSize() > 1
                && !measurements(first, 1).isEmpty() && !measurements(second, 1).isEmpty()
                && Objects.equals(otherNbt(first), otherNbt(second));
    }

    /**
     * Joins the portion vanilla is about to move, before vanilla shrinks the source or grows the destination.
     * The new list already has the destination's next count, so its subsequent setCount keeps this data.
     */
    public static void stageTransfer(ItemStack target, ItemStack source, int amount) {
        int targetCount = target.getCount();
        if (target == source || amount <= 0 || amount > source.getCount()
                || amount + targetCount > MAX_SPECIMENS || (targetCount > 0 && !target.isOf(source.getItem()))) {
            return;
        }
        List<Measurements> from = measurements(source);
        if (from.isEmpty()) {
            return;
        }
        List<Measurements> into = measurements(target);
        if (targetCount == 0 || !into.isEmpty()) {
            write(target, SpecimenBatch.appendTail(into, from, amount));
        }
    }

    /** Copies the exact tail that an ItemStack.split call removes from its source. */
    public static void copySplitMeasurements(ItemStack source, ItemStack split) {
        List<Measurements> specimens = measurements(source);
        if (!specimens.isEmpty() && split.getCount() > 0) {
            write(split, SpecimenBatch.tail(specimens, split.getCount()));
        }
    }

    /** Keeps measurement counts synchronized when eating, dropping, cloning, or moving fish. */
    public static void resizeMeasurements(ItemStack stack, int newCount) {
        int oldCount = stack.getCount();
        if (newCount < 1 || newCount > MAX_SPECIMENS || newCount == oldCount) {
            return;
        }
        NbtCompound data = stack.getSubNbt(Reeled.MOD_ID);
        if (data == null || !data.contains(SPECIMENS, NbtElement.INT_ARRAY_TYPE)) {
            return;
        }
        List<Measurements> specimens = measurements(stack);
        if (!specimens.isEmpty()) {
            write(stack, SpecimenBatch.resize(specimens, newCount));
        }
    }

    private static void write(ItemStack stack, List<Measurements> specimens) {
        NbtCompound data = stack.getOrCreateSubNbt(Reeled.MOD_ID);
        Measurements first = specimens.get(0);
        // Keep the original NBT format for single fish and homogeneous stacks.
        if (specimens.stream().allMatch(first::equals)) {
            data.remove(SPECIMENS);
            data.putInt(LENGTH, first.lengthCm());
            data.putInt(WEIGHT, first.weightGrams());
            return;
        }

        int[] encoded = new int[specimens.size() * FIELDS_PER_SPECIMEN];
        for (int i = 0; i < specimens.size(); i++) {
            Measurements specimen = specimens.get(i);
            encoded[i * FIELDS_PER_SPECIMEN] = specimen.lengthCm();
            encoded[i * FIELDS_PER_SPECIMEN + 1] = specimen.weightGrams();
        }
        data.remove(LENGTH);
        data.remove(WEIGHT);
        data.putIntArray(SPECIMENS, encoded);
    }

    private static NbtCompound otherNbt(ItemStack stack) {
        NbtCompound root = stack.getNbt().copy();
        NbtCompound reeled = root.getCompound(Reeled.MOD_ID);
        reeled.remove(LENGTH);
        reeled.remove(WEIGHT);
        reeled.remove(SPECIMENS);
        if (reeled.isEmpty()) {
            root.remove(Reeled.MOD_ID);
        }
        return root.isEmpty() ? null : root;
    }
}
