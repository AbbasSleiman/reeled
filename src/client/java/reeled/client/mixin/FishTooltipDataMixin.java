package reeled.client.mixin;

import java.util.Optional;
import net.minecraft.client.item.TooltipData;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import reeled.client.fish.FishTooltip;
import reeled.fish.FishSpecies;
import reeled.fish.FishStacks;
import reeled.registry.ReeledItems;

/** Supplies fish tooltip data through the vanilla item tooltip entry point, on the client only. */
@Mixin(ItemStack.class)
abstract class FishTooltipDataMixin {
    @Inject(method = "getTooltipData", at = @At("RETURN"), cancellable = true)
    private void reeled$addFishDetails(CallbackInfoReturnable<Optional<TooltipData>> callback) {
        ItemStack stack = (ItemStack) (Object) this;
        FishSpecies species = ReeledItems.speciesOf(stack.getItem());
        if (species != null && callback.getReturnValue().isEmpty()) {
            callback.setReturnValue(Optional.of(new FishTooltip.Data(
                    species, FishStacks.measurements(stack), stack.getItem().getFoodComponent())));
        }
    }
}
