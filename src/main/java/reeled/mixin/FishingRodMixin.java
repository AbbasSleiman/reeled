package reeled.mixin;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.FishingRodItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import reeled.fishing.FishingSessions;
import reeled.fishing.FishingSounds;

/** Captures the exact rod and hand that spawned a vanilla bobber on the server. */
@Mixin(FishingRodItem.class)
abstract class FishingRodMixin {
    @ModifyArg(method = "use", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/World;playSound(Lnet/minecraft/entity/player/PlayerEntity;DDDLnet/minecraft/sound/SoundEvent;Lnet/minecraft/sound/SoundCategory;FF)V"), index = 4)
    private SoundEvent reeled$useFishingSounds(SoundEvent sound) {
        if (sound == SoundEvents.ENTITY_FISHING_BOBBER_THROW) {
            return FishingSounds.CAST;
        }
        if (sound == SoundEvents.ENTITY_FISHING_BOBBER_RETRIEVE) {
            return FishingSounds.REEL_FINISH;
        }
        return sound;
    }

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
