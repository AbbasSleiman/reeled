package reeled.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import reeled.fish.FishStacks;

/** Carries measurements when the cursor adds fish to an occupied slot. */
@Mixin(Slot.class)
abstract class SlotMixin {
    @WrapOperation(method = "insertStack(Lnet/minecraft/item/ItemStack;I)Lnet/minecraft/item/ItemStack;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;canCombine(Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;)Z"))
    private boolean reeled$canCombineFish(ItemStack target, ItemStack source, Operation<Boolean> original) {
        return original.call(target, source) || FishStacks.canMergeMeasured(target, source);
    }

    @WrapOperation(method = "insertStack(Lnet/minecraft/item/ItemStack;I)Lnet/minecraft/item/ItemStack;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;decrement(I)V"))
    private void reeled$moveFish(ItemStack source, int amount, Operation<Void> original,
                                 @Local(index = 3) ItemStack target) {
        FishStacks.stageTransfer(target, source, amount);
        original.call(source, amount);
    }
}
