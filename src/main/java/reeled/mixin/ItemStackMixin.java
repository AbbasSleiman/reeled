package reeled.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import reeled.fish.FishSpecies;
import reeled.fish.FishStacks;
import reeled.registry.ReeledItems;

/** Keeps fish measurements with the corresponding items during count changes and splits. */
@Mixin(ItemStack.class)
abstract class ItemStackMixin {
    @Inject(method = "setCount", at = @At("HEAD"))
    private void reeled$resizeFish(int count, CallbackInfo callback) {
        FishStacks.resizeMeasurements((ItemStack) (Object) this, count);
    }

    @WrapOperation(method = "split",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;copyWithCount(I)Lnet/minecraft/item/ItemStack;"))
    private ItemStack reeled$copyFishTail(ItemStack source, int size, Operation<ItemStack> original) {
        ItemStack split = original.call(source, size);
        FishStacks.copySplitMeasurements(source, split);
        return split;
    }

    @Inject(method = "getMaxCount", at = @At("RETURN"), cancellable = true)
    private void reeled$limitCatchStack(CallbackInfoReturnable<Integer> callback) {
        ItemStack stack = (ItemStack) (Object) this;
        FishSpecies species = ReeledItems.speciesOf(stack.getItem());
        // Unmeasured vanilla stacks can already exist in saves, loot tables, or villager inventories.
        if (species != null && species.rarity().maxStackSize() < callback.getReturnValueI()
                && !FishStacks.measurements(stack).isEmpty()) {
            callback.setReturnValue(species.rarity().maxStackSize());
        }
    }
}
