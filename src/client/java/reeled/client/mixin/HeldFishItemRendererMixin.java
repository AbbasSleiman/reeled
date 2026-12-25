package reeled.client.mixin;

import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import reeled.fish.FishHeldScale;
import reeled.fish.FishStacks;
import reeled.registry.ReeledItems;

/** Client-only hand scaling; inventory icons, dropped items, and journal drawings retain their size. */
@Mixin(ItemRenderer.class)
abstract class HeldFishItemRendererMixin {
    @Inject(method = "renderItem(Lnet/minecraft/item/ItemStack;"
            + "Lnet/minecraft/client/render/model/json/ModelTransformationMode;Z"
            + "Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;"
            + "IILnet/minecraft/client/render/model/BakedModel;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/math/MatrixStack;push()V",
                    ordinal = 0, shift = At.Shift.AFTER))
    private void reeled$scaleHeldFish(ItemStack stack, ModelTransformationMode mode, boolean left,
                                      MatrixStack matrices, VertexConsumerProvider vertices,
                                      int light, int overlay, BakedModel model, CallbackInfo callback) {
        if (!mode.isFirstPerson() && mode != ModelTransformationMode.THIRD_PERSON_LEFT_HAND
                && mode != ModelTransformationMode.THIRD_PERSON_RIGHT_HAND) return;
        var species = ReeledItems.speciesOf(stack.getItem());
        if (species == null) return;
        float scale = FishHeldScale.scale(species, FishStacks.lastMeasurement(stack));
        // Vanilla owns this pushed matrix and pops it after rendering, including the enchantment pass.
        matrices.scale(scale, scale, scale);
    }
}
