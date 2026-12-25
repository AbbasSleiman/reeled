package reeled.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import java.util.Comparator;
import java.util.Iterator;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import reeled.fish.FishStacks;

/** Keeps specimen ownership aligned with vanilla's cursor and quick-move count changes. */
@Mixin(ScreenHandler.class)
abstract class ScreenHandlerMixin {
    @Shadow private int quickCraftButton;
    @Shadow public abstract ItemStack getCursorStack();

    @WrapOperation(method = "canInsertItemIntoSlot",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;canCombine(Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;)Z"))
    private static boolean reeled$canPreviewFishMerge(ItemStack first, ItemStack second, Operation<Boolean> original) {
        return original.call(first, second) || FishStacks.canMergeMeasured(first, second);
    }

    @WrapOperation(method = {"internalOnSlotClick", "insertItem"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;canCombine(Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;)Z"))
    private boolean reeled$canCombineFish(ItemStack first, ItemStack second, Operation<Boolean> original) {
        return original.call(first, second) || FishStacks.canMergeMeasured(first, second);
    }

    @WrapOperation(method = "insertItem",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;setCount(I)V", ordinal = 0))
    private void reeled$moveWholeStack(ItemStack source, int count, Operation<Void> original,
                                       @Local(index = 8) ItemStack target) {
        FishStacks.stageTransfer(target, source, source.getCount() - count);
        original.call(source, count);
    }

    @WrapOperation(method = "insertItem",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;decrement(I)V"))
    private void reeled$movePartialStack(ItemStack source, int amount, Operation<Void> original,
                                        @Local(index = 8) ItemStack target) {
        FishStacks.stageTransfer(target, source, amount);
        original.call(source, amount);
    }

    @WrapOperation(method = "internalOnSlotClick",
            at = @At(value = "INVOKE", target = "Ljava/util/Optional;ifPresent(Ljava/util/function/Consumer;)V", ordinal = 1))
    private void reeled$takeIntoCursor(Optional<ItemStack> taken, Consumer<ItemStack> consumer, Operation<Void> original,
                                       @Local(index = 9) ItemStack cursor) {
        original.call(taken, (Consumer<ItemStack>) portion -> {
            FishStacks.stageTransfer(cursor, portion, portion.getCount());
            consumer.accept(portion);
        });
    }

    @WrapOperation(method = "internalOnSlotClick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;increment(I)V"))
    private void reeled$collectIntoCursor(ItemStack cursor, int count, Operation<Void> original,
                                          @Local(index = 14) ItemStack taken) {
        FishStacks.stageTransfer(cursor, taken, count);
        original.call(cursor, count);
    }

    @WrapOperation(method = "internalOnSlotClick",
            at = @At(value = "INVOKE", target = "Ljava/util/Set;iterator()Ljava/util/Iterator;", ordinal = 1))
    private Iterator<Slot> reeled$orderDragSlots(Set<Slot> slots, Operation<Iterator<Slot>> original) {
        // Both sides must distribute the same specimens even when their slot sets have different iteration order.
        if (!FishStacks.measurements(getCursorStack()).isEmpty()) {
            return slots.stream().sorted(Comparator.comparingInt(slot -> slot.id)).iterator();
        }
        return original.call(slots);
    }

    @WrapOperation(method = "internalOnSlotClick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;copyWithCount(I)Lnet/minecraft/item/ItemStack;", ordinal = 0))
    private ItemStack reeled$distributeFish(ItemStack source, int count, Operation<ItemStack> original,
                                            @Local(index = 10) Slot slot,
                                            @Share("fishDragRemainder") LocalRef<ItemStack> remainder) {
        if (FishStacks.measurements(source).isEmpty()) {
            return original.call(source, count);
        }
        ItemStack previous = slot.getStack();
        int added = count - previous.getCount();
        if (added <= 0) {
            return previous;
        }

        ItemStack portion;
        if (quickCraftButton == 2) {
            // Creative middle-drag explicitly copies the item rather than consuming it.
            portion = original.call(source, added);
        } else {
            if (remainder.get() == null) {
                remainder.set(source.copy());
            }
            portion = remainder.get().split(added);
        }
        if (previous.isEmpty()) {
            return portion;
        }
        ItemStack combined = previous.copy();
        FishStacks.stageTransfer(combined, portion, portion.getCount());
        combined.increment(portion.getCount());
        return combined;
    }
}
