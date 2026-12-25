package reeled;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reeled.fishing.FishingSessions;
import reeled.fishing.FishingSounds;
import reeled.registry.ReeledItems;
import reeled.rod.RodSetupScreenHandler;
import reeled.artifact.ArtifactLoot;
import reeled.fishing.FishingParticles;
import reeled.foraging.InsectForaging;
import reeled.spot.WaterInsight;
import reeled.spot.WaterSpots;

/** Initializes shared mod code on both the client and the dedicated server. */
public final class Reeled implements ModInitializer {
    public static final String MOD_ID = "reeled";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ReeledItems.register();
        RodSetupScreenHandler.register();
        FishingSounds.register();
        reeled.fishing.FishingParticles.register();
        FishingSessions.register();
        reeled.foraging.InsectForaging.register();
        reeled.artifact.ArtifactLoot.register();
        reeled.spot.WaterSpots.register();
        reeled.spot.WaterInsight.register();
        LOGGER.info("Reeled initialized.");
    }
}
