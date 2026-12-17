package reeled.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import reeled.item.FishStacks;

/** Preserves fish measurements when catches and picked-up items enter the player's inventory. */
@Mixin(PlayerInventory.class)
abstract class PlayerInventoryMixin {
    @WrapOperation(method = "canStackAddMore",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;canCombine(Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;)Z"))
    private boolean reeled$canCombineFish(ItemStack target, ItemStack source, Operation<Boolean> original) {
        return original.call(target, source) || FishStacks.canMergeMeasured(target, source);
    }

    @WrapOperation(method = "addStack(ILnet/minecraft/item/ItemStack;)I",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;increment(I)V"))
    private void reeled$moveFish(ItemStack target, int amount, Operation<Void> original,
                                 @Local(argsOnly = true) ItemStack source) {
        FishStacks.stageTransfer(target, source, amount);
        original.call(target, amount);
    }
}
