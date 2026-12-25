package reeled.mixin;

import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.AbstractCookingRecipe;
import net.minecraft.registry.DynamicRegistryManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import reeled.fish.FishStacks;

/** Carries fish measurements through campfire cooking and other inventory-based crafting calls. */
@Mixin(AbstractCookingRecipe.class)
abstract class AbstractCookingRecipeMixin {
    @Inject(method = "craft", at = @At("RETURN"), cancellable = true)
    private void reeled$keepCookedMeasurements(Inventory input, DynamicRegistryManager registries,
                                                CallbackInfoReturnable<ItemStack> callback) {
        if (input.size() > 0) {
            ItemStack result = callback.getReturnValue();
            ItemStack cooked = FishStacks.cookedResult(input.getStack(0), result);
            if (cooked != result) {
                callback.setReturnValue(cooked);
            }
        }
    }
}
