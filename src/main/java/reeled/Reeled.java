package reeled;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Initializes shared mod code on both the client and the dedicated server. */
public final class Reeled implements ModInitializer {
    public static final String MOD_ID = "reeled";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        // A startup marker confirms Fabric found and invoked the common entrypoint.
        LOGGER.info("Reeled initialized.");
    }
}
