package reeled.fishing;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import reeled.Reeled;
import reeled.debug.FishingPlaytest;

/** Sends the server's landing effect with a visual-only fish stack and the bobber's last position. */
public final class FishLanding {
    public static final Identifier PLAY = new Identifier(Reeled.MOD_ID, "fish_landing");

    private FishLanding() {}

    static void send(ServerPlayerEntity angler, FishingBobberEntity bobber, ItemStack fish) {
        for (ServerPlayerEntity watcher : PlayerLookup.tracking(bobber)) {
            if (watcher != angler) {
                sendTo(watcher, angler, bobber, fish);
            }
        }
        sendTo(angler, angler, bobber, fish);
    }

    private static void sendTo(ServerPlayerEntity watcher, ServerPlayerEntity angler,
                               FishingBobberEntity bobber, ItemStack fish) {
        if (!ServerPlayNetworking.canSend(watcher, PLAY)) {
            return;
        }
        var packet = PacketByteBufs.create();
        packet.writeVarInt(angler.getId());
        packet.writeDouble(bobber.getX());
        packet.writeDouble(bobber.getY());
        packet.writeDouble(bobber.getZ());
        packet.writeItemStack(FishingPlaytest.visualStack(angler, fish));
        ServerPlayNetworking.send(watcher, PLAY, packet);
    }
}
