package reeled.client;

import net.fabricmc.api.ClientModInitializer;
import reeled.Reeled;
import reeled.fish.FishCatalog;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import reeled.journal.FishJournal;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.network.PacketByteBuf;
import java.util.HashMap;
import java.util.Map;
import reeled.client.fish.FishSlotFrame;
import reeled.client.fish.FishTooltip;
import reeled.client.fishing.FishingHud;
import reeled.client.fishing.FishingPullParticle;
import reeled.client.fishing.FishLandingRenderer;
import reeled.client.foraging.ForagingClient;
import reeled.client.journal.FishJournalScreen;
import reeled.client.model.ItemResourceModels;
import reeled.client.rod.RodSetupClient;
import reeled.client.rod.RodVisuals;
import reeled.client.spot.WaterInsightClient;

/** Owns client initialization; Fabric never invokes this entrypoint on a dedicated server. */
public final class ReeledClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(FishJournal.OPEN, (client, handler, buf, responseSender) -> {
            Map<String, FishJournal.Record> records = new HashMap<>();
            int size = buf.readVarInt();
            // The roster now exceeds 64; validate against the shared catalog rather than truncating records.
            if (size < 0 || size > FishCatalog.SPECIES.size()) return;
            for (int i = 0; i < size; i++) records.put(buf.readString(128),
                    new FishJournal.Record(buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));
            client.execute(() -> client.setScreen(new FishJournalScreen(records)));
        });
        ItemResourceModels.register();
        RodVisuals.register();
        RodSetupClient.register();
        WaterInsightClient.register();
        ForagingClient.register();
        FishingPullParticle.register();
        new FishLandingRenderer().register();
        FishTooltip.register();
        FishSlotFrame.register();
        new FishingHud().register();
        Reeled.LOGGER.info("Reeled client initialized.");
    }
}
