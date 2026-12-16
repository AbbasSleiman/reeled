package reeled.client;

import net.fabricmc.api.ClientModInitializer;
import reeled.Reeled;

/** Owns client initialization; Fabric never invokes this entrypoint on a dedicated server. */
public final class ReeledClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Keep presentation setup here as screens, input, and rendering are introduced.
        Reeled.LOGGER.info("Reeled client initialized.");
    }
}
