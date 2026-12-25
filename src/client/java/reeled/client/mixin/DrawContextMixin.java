package reeled.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.client.gui.tooltip.TooltipComponent;
import org.joml.Vector2ic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import reeled.client.rod.RodSetupClient;
import reeled.client.fish.FishTooltip;

/** Substitutes a rarity frame only when vanilla is drawing a fish tooltip. */
@Mixin(DrawContext.class)
abstract class DrawContextMixin {
    private static final int TOOLTIP_DEPTH = 400;

    @Inject(method = "drawItemInSlot(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/item/ItemStack;IILjava/lang/String;)V",
            at = @At("TAIL"))
    private void reeled$drawRodBait(TextRenderer font, ItemStack stack, int x, int y, String count,
                                   CallbackInfo callback) {
        RodSetupClient.drawBadge((DrawContext) (Object) this, font, stack, x, y);
    }

    @WrapOperation(
            method = "drawTooltip(Lnet/minecraft/client/font/TextRenderer;Ljava/util/List;IILnet/minecraft/client/gui/tooltip/TooltipPositioner;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/DrawContext;draw(Ljava/lang/Runnable;)V")
    )
    private void reeled$drawFishBackground(DrawContext context, Runnable background, Operation<Void> original,
                                          @Local(argsOnly = true) List<TooltipComponent> components,
                                          @Local(index = 8) int width, @Local(index = 9) int height,
                                          @Local Vector2ic position) {
        // Yarn 1.20.1 stores the measured tooltip bounds in slots 8 and 9 before positioning it.
        for (TooltipComponent component : components) {
            if (component instanceof FishTooltip fish) {
                original.call(context,
                        (Runnable) () -> fish.drawBackground(context, position.x(), position.y(), width, height, TOOLTIP_DEPTH));
                return;
            }
        }
        original.call(context, background);
    }
}
