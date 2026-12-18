package reeled.client.mixin;

import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import reeled.client.FishingRodRenderer;

/** Supplies the holder to Fabric's dynamic rod renderer during the vanilla held-item call. */
@Mixin(ItemRenderer.class)
abstract class ItemRendererMixin {
    @Redirect(method = "renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;"
            + "Lnet/minecraft/client/render/model/json/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;"
            + "Lnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/world/World;III)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/item/ItemRenderer;renderItem("
                    + "Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformationMode;Z"
                    + "Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;"
                    + "IILnet/minecraft/client/render/model/BakedModel;)V"))
    private void reeled$renderWithHolder(ItemRenderer renderer, ItemStack stack, ModelTransformationMode mode,
                                        boolean leftHanded, MatrixStack matrices, VertexConsumerProvider buffers,
                                        int light, int overlay, BakedModel model, LivingEntity holder) {
        if (stack.isOf(Items.FISHING_ROD)) {
            FishingRodRenderer.withHolder(holder,
                    () -> renderer.renderItem(stack, mode, leftHanded, matrices, buffers, light, overlay, model));
        } else {
            renderer.renderItem(stack, mode, leftHanded, matrices, buffers, light, overlay, model);
        }
    }
}
