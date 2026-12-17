package reeled.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import reeled.item.FishStacks;

/** Allows compatible dropped stacks to merge without losing the measurements on either entity. */
@Mixin(ItemEntity.class)
abstract class ItemEntityMixin {
    @WrapOperation(method = "canMerge(Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/nbt/NbtCompound;equals(Ljava/lang/Object;)Z"))
    private static boolean reeled$canCombineFish(NbtCompound firstTag, Object secondTag, Operation<Boolean> original,
                                                ItemStack first, ItemStack second) {
        // Dropped items compare NBT directly after vanilla has checked the item and stack capacity.
        return original.call(firstTag, secondTag) || FishStacks.canMergeMeasured(first, second);
    }

    @WrapOperation(method = "merge(Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;I)Lnet/minecraft/item/ItemStack;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;copyWithCount(I)Lnet/minecraft/item/ItemStack;"))
    private static ItemStack reeled$moveFish(ItemStack target, int count, Operation<ItemStack> original,
                                            ItemStack into, ItemStack source, int limit) {
        if (FishStacks.measurements(source).isEmpty()) {
            return original.call(target, count);
        }
        ItemStack copy = original.call(target, target.getCount());
        FishStacks.stageTransfer(copy, source, count - target.getCount());
        copy.setCount(count);
        return copy;
    }
}
