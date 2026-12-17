package reeled.client.mixin;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.FishingBobberEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.projectile.FishingBobberEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import reeled.client.FishingLineRenderer;

/** Replaces only the bobber renderer's fishing line while keeping its hand and camera calculations. */
@Mixin(FishingBobberEntityRenderer.class)
abstract class FishingBobberRendererMixin {
    private static final String RENDER = "render(Lnet/minecraft/entity/projectile/FishingBobberEntity;FF"
            + "Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V";

    @Redirect(method = RENDER, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/RenderLayer;getLineStrip()Lnet/minecraft/client/render/RenderLayer;"))
    private RenderLayer reeled$useRibbonLayer() {
        return FishingLineRenderer.LAYER;
    }

    @Redirect(method = RENDER, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/entity/FishingBobberEntityRenderer;renderFishingLine(FFF"
                    + "Lnet/minecraft/client/render/VertexConsumer;Lnet/minecraft/client/util/math/MatrixStack$Entry;FF)V"))
    private void reeled$drawRibbon(float x, float y, float z, VertexConsumer buffer, MatrixStack.Entry entry,
                                  float segmentStart, float segmentEnd, FishingBobberEntity bobber, float yaw,
                                  float tickDelta, MatrixStack matrices, VertexConsumerProvider buffers, int light) {
        // The vanilla loop still supplies the attachment offsets. Draw the whole ribbon on its first iteration.
        if (segmentStart == 0.0f) {
            FishingLineRenderer.draw(bobber, x, y, z, buffer, entry, tickDelta, light);
        }
    }
}
