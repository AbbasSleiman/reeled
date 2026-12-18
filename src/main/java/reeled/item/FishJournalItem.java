package reeled.item;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import reeled.journal.FishJournal;

/** Opens the personal, server-backed catch journal when used. */
public final class FishJournalItem extends Item {
    public FishJournalItem(Settings settings) { super(settings); }

    @Override
    public TypedActionResult<ItemStack> use(World world, net.minecraft.entity.player.PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (!world.isClient && player instanceof net.minecraft.server.network.ServerPlayerEntity serverPlayer) {
            ServerPlayNetworking.send(serverPlayer, FishJournal.OPEN, FishJournal.snapshot(serverPlayer));
        }
        return TypedActionResult.success(stack, world.isClient);
    }
}
