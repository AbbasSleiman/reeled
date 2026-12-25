package reeled.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.block.entity.HopperBlockEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import reeled.fish.FishStacks;

/** Preserves measured fish moved into occupied stacks by vanilla hoppers. */
@Mixin(HopperBlockEntity.class)
abstract class HopperBlockEntityMixin {
    @WrapOperation(method = "canMergeItems",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;canCombine(Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;)Z"))
    private static boolean reeled$canCombineFish(ItemStack target, ItemStack source, Operation<Boolean> original) {
        return original.call(target, source) || FishStacks.canMergeMeasured(target, source);
    }

    @WrapOperation(method = "transfer(Lnet/minecraft/inventory/Inventory;Lnet/minecraft/inventory/Inventory;Lnet/minecraft/item/ItemStack;ILnet/minecraft/util/math/Direction;)Lnet/minecraft/item/ItemStack;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;decrement(I)V"))
    private static void reeled$moveFish(ItemStack source, int amount, Operation<Void> original,
                                        @Local(index = 5) ItemStack target) {
        FishStacks.stageTransfer(target, source, amount);
        original.call(source, amount);
    }
}
