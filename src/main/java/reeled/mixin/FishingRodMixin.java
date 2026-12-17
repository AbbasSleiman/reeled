package reeled.mixin;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.FishingRodItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import reeled.fishing.FishingSessions;

/** Captures the exact rod and hand that spawned a vanilla bobber on the server. */
@Mixin(FishingRodItem.class)
abstract class FishingRodMixin {
    @Inject(method = "use", at = @At("RETURN"))
    private void reeled$trackCast(World world, PlayerEntity player, Hand hand,
                                  CallbackInfoReturnable<TypedActionResult<ItemStack>> callback) {
        // Vanilla clears fishHook on retrieval, so a remaining bobber here is a new cast.
        if (player instanceof ServerPlayerEntity serverPlayer && player.fishHook != null
                && player.getStackInHand(hand).isOf(Items.FISHING_ROD)) {
            FishingSessions.trackCast(serverPlayer, hand, player.fishHook);
        }
    }
}
