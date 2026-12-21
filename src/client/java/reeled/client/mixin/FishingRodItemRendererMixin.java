package reeled.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import reeled.client.RodBend;

/** Applies bend only to a rod being rendered in the local angler's hand. */
@Mixin(ItemRenderer.class)
abstract class FishingRodItemRendererMixin {
    @Unique private float reeled$rodBend;

    @WrapOperation(method = "renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;"
            + "Lnet/minecraft/client/render/model/json/ModelTransformationMode;Z"
            + "Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;"
            + "Lnet/minecraft/world/World;III)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/item/ItemRenderer;renderItem(Lnet/minecraft/item/ItemStack;"
                    + "Lnet/minecraft/client/render/model/json/ModelTransformationMode;Z"
                    + "Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;"
                    + "IILnet/minecraft/client/render/model/BakedModel;)V"))
    private void reeled$renderHeldRod(ItemRenderer renderer, ItemStack stack, ModelTransformationMode mode,
                                      boolean left, MatrixStack matrices, VertexConsumerProvider vertices,
                                      int light, int overlay, BakedModel model, Operation<Void> original,
                                      @Local(argsOnly = true) LivingEntity holder) {
        float previous = reeled$rodBend;
        boolean held = mode.isFirstPerson() || mode == ModelTransformationMode.THIRD_PERSON_LEFT_HAND
                || mode == ModelTransformationMode.THIRD_PERSON_RIGHT_HAND;
        reeled$rodBend = held ? RodBend.amount(holder, stack) : 0;
        try {
            original.call(renderer, stack, mode, left, matrices, vertices, light, overlay, model);
        } finally {
            reeled$rodBend = previous;
        }
    }

    @WrapOperation(method = "renderBakedItemQuads", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/VertexConsumer;quad(Lnet/minecraft/client/util/math/MatrixStack$Entry;"
                    + "Lnet/minecraft/client/render/model/BakedQuad;FFFII)V"))
    private void reeled$bendRodQuad(VertexConsumer consumer, MatrixStack.Entry matrices, BakedQuad quad,
                                    float red, float green, float blue, int light, int overlay, Operation<Void> original) {
        if (reeled$rodBend <= 0.001f) {
            original.call(consumer, matrices, quad, red, green, blue, light, overlay);
        } else {
            RodBend.emit(quad, reeled$rodBend,
                    part -> original.call(consumer, matrices, part, red, green, blue, light, overlay));
        }
    }
}
