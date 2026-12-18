package reeled.client.mixin;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.FishingBobberEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.projectile.FishingBobberEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import reeled.client.FishingLineRenderPass;

/** Keeps the vanilla bobber and queues its line for rendering after the held rod. */
@Mixin(FishingBobberEntityRenderer.class)
abstract class FishingBobberRendererMixin {
    private static final String RENDER = "render(Lnet/minecraft/entity/projectile/FishingBobberEntity;FF"
            + "Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V";

    @Redirect(method = RENDER, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/entity/FishingBobberEntityRenderer;renderFishingLine(FFF"
                    + "Lnet/minecraft/client/render/VertexConsumer;Lnet/minecraft/client/util/math/MatrixStack$Entry;FF)V"))
    private void reeled$drawRibbon(float x, float y, float z, VertexConsumer buffer, MatrixStack.Entry entry,
                                  float segmentStart, float segmentEnd, FishingBobberEntity bobber, float yaw,
                                  float tickDelta, MatrixStack matrices, VertexConsumerProvider buffers, int light) {
        // Keep the vanilla hand offset as a fallback if a rod tip is outside the render pass.
        if (segmentStart == 0.0f) {
            FishingLineRenderPass.queue(bobber, x, y, z, light);
        }
    }
}
