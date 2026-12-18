package reeled.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.Recipe;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.util.collection.DefaultedList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import reeled.item.FishStacks;

/** Lets furnaces and smokers carry individual fish through their input and output slots. */
@Mixin(AbstractFurnaceBlockEntity.class)
abstract class AbstractFurnaceBlockEntityMixin {
    @WrapOperation(method = {"canAcceptRecipeOutput", "craftRecipe"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/recipe/Recipe;getOutput(Lnet/minecraft/registry/DynamicRegistryManager;)Lnet/minecraft/item/ItemStack;"))
    private static ItemStack reeled$useMeasuredRecipeResult(Recipe<?> recipe, DynamicRegistryManager registries,
                                                            Operation<ItemStack> original,
                                                            @Local(argsOnly = true) DefaultedList<ItemStack> slots) {
        return FishStacks.cookedResult(slots.get(0), original.call(recipe, registries));
    }

    @WrapOperation(method = "canAcceptRecipeOutput",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;areItemsEqual(Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;)Z"))
    private static boolean reeled$canStoreCookedFish(ItemStack existing, ItemStack result, Operation<Boolean> original,
                                                      @Local(argsOnly = true) DefaultedList<ItemStack> slots) {
        if (FishStacks.isFishCooking(slots.get(0), result)) {
            // Pause if adding this fish would mix measured catches with unmeasured food.
            return ItemStack.canCombine(existing, result) || FishStacks.canMergeMeasured(existing, result);
        }
        return original.call(existing, result);
    }

    @WrapOperation(method = "craftRecipe",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;increment(I)V"))
    private static void reeled$addCookedSpecimen(ItemStack output, int count, Operation<Void> original,
                                                 @Local(index = 5) ItemStack cooked) {
        FishStacks.stageTransfer(output, cooked, count);
        original.call(output, count);
    }
}
