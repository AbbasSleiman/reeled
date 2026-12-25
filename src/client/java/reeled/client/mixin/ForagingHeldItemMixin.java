package reeled.client.mixin;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import reeled.client.foraging.ForagingClient;

/** Replaces the local hand's normal attack animation with its timed gathering scoop. */
@Mixin(HeldItemRenderer.class)
abstract class ForagingHeldItemMixin {
    /** Suppresses vanilla's sideways swing while the server-confirmed scoop is active. */
    @ModifyVariable(method = "renderFirstPersonItem", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private float reeled$replaceHandSwing(float swing, AbstractClientPlayerEntity player, float tickDelta,
                                         float pitch, Hand hand, float swingProgress, ItemStack stack,
                                         float equipProgress, MatrixStack matrices,
                                         VertexConsumerProvider buffers, int light) {
        return ForagingClient.active(stack, hand) ? 0 : swing;
    }

    /** Uses vanilla's scoped matrix so the other hand and subsequent renders stay unchanged. */
    @Inject(method = "renderFirstPersonItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/util/math/MatrixStack;push()V", shift = At.Shift.AFTER))
    private void reeled$scoopHand(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand,
                                 float swingProgress, ItemStack stack, float equipProgress, MatrixStack matrices,
                                 VertexConsumerProvider buffers, int light, CallbackInfo callback) {
        if (ForagingClient.active(stack, hand)) ForagingClient.apply(matrices, tickDelta);
    }
}

