package reeled.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import reeled.client.fish.FishSlotFrame;

/** Inserts the fish frame before the actual slot icon, including vanilla's drag previews. */
@Mixin(HandledScreen.class)
abstract class HandledScreenMixin {
    @WrapOperation(method = "drawSlot",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/DrawContext;drawItem(Lnet/minecraft/item/ItemStack;III)V"))
    private void reeled$drawFishSlotFrame(DrawContext context, ItemStack stack, int x, int y,
                                          int seed, Operation<Void> original) {
        FishSlotFrame.draw(context, stack, x, y);
        original.call(context, stack, x, y, seed);
    }
}
