package reeled.client.mixin;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.FishingBobberEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import reeled.client.BaitClient;
import reeled.client.BobberMotion;
import reeled.client.FishingLineRenderer;
import reeled.client.RodVisuals;
import reeled.fishing.RodCast;
import reeled.fishing.FishSpecies.Bait;

/** Gives custom casts their bobber skin, hand attachment, and line while retaining vanilla geometry. */
@Mixin(FishingBobberEntityRenderer.class)
abstract class FishingBobberRendererMixin {
    private static final String RENDER = "render(Lnet/minecraft/entity/projectile/FishingBobberEntity;FF"
            + "Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V";

    // Sample once so the floating sprite, bait, and line all use the same pose for this frame.
    @Inject(method = RENDER, at = @At("HEAD"))
    private void reeled$sampleMotion(FishingBobberEntity bobber, float yaw, float tickDelta, MatrixStack matrices,
                                     VertexConsumerProvider buffers, int light, CallbackInfo callback,
                                     @Share("motion") LocalRef<BobberMotion> motion) {
        motion.set(BobberMotion.sample(bobber, tickDelta));
    }

    @Redirect(method = RENDER, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/util/math/MatrixStack;scale(FFF)V", ordinal = 0))
    private void reeled$scaleBobber(MatrixStack matrices, float x, float y, float z,
                                    @Share("motion") LocalRef<BobberMotion> motion) {
        motion.get().scaleSprite(matrices, x, y, z);
    }

    @Inject(method = RENDER, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/util/math/MatrixStack;peek()Lnet/minecraft/client/util/math/MatrixStack$Entry;",
            ordinal = 0))
    private void reeled$alignBobber(FishingBobberEntity bobber, float yaw, float tickDelta, MatrixStack matrices,
                                     VertexConsumerProvider buffers, int light, CallbackInfo callback,
                                     @Share("motion") LocalRef<BobberMotion> motion) {
        motion.get().alignSprite(matrices);
    }

    @Inject(method = RENDER, at = @At("TAIL"))
    private void reeled$drawBait(FishingBobberEntity bobber, float yaw, float tickDelta,
                                 MatrixStack matrices, VertexConsumerProvider buffers, int light, CallbackInfo callback,
                                 @Share("motion") LocalRef<BobberMotion> motion) {
        var bait = ((RodCast) bobber).reeled$bait();
        if (bait != null) {
            BaitClient.drawOnHook(bobber, matrices, buffers, light, motion.get(), bait);
        }
    }

    @ModifyArg(method = RENDER, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/entity/FishingBobberEntityRenderer;vertex(Lnet/minecraft/client/render/VertexConsumer;Lorg/joml/Matrix4f;Lorg/joml/Matrix3f;IFIII)V"),
            index = 3, require = 4)
    private int reeled$lightFireflyBobber(int light, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true)
                                        FishingBobberEntity bobber) {
        return ((RodCast) bobber).reeled$bait() == Bait.FIREFLY ? 0xF000F0 : light;
    }

    // The first buffer in vanilla render draws the camera-facing bobber and hook.
    @Redirect(method = RENDER, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/render/VertexConsumerProvider;getBuffer(Lnet/minecraft/client/render/RenderLayer;)Lnet/minecraft/client/render/VertexConsumer;"))
    private VertexConsumer reeled$useBobberSkin(VertexConsumerProvider buffers, RenderLayer vanilla,
                                              FishingBobberEntity bobber, float yaw, float tickDelta,
                                              MatrixStack matrices, VertexConsumerProvider renderBuffers, int light) {
        RenderLayer skin = RodVisuals.of(bobber).bobber();
        return buffers.getBuffer(skin == null ? vanilla : skin);
    }

    @Redirect(method = RENDER, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/item/ItemStack;isOf(Lnet/minecraft/item/Item;)Z"))
    private boolean reeled$isMainHandCast(ItemStack stack, Item vanillaRod, FishingBobberEntity bobber,
                                        float yaw, float tickDelta, MatrixStack matrices,
                                        VertexConsumerProvider buffers, int light) {
        RodCast cast = (RodCast) bobber;
        return cast.reeled$rodHand() == Hand.MAIN_HAND;
    }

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
                                  float tickDelta, MatrixStack matrices, VertexConsumerProvider buffers, int light,
                                  @Share("motion") LocalRef<BobberMotion> motion) {
        // The vanilla loop still supplies the attachment offsets. Draw the whole ribbon on its first iteration.
        if (segmentStart == 0.0f) {
            FishingLineRenderer.draw(bobber, x, y, z, buffer, entry, tickDelta, light, motion.get().heave());
        }
    }
}
