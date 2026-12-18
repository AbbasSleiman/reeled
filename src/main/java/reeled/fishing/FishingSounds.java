package reeled.fishing;

import java.util.List;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import reeled.Reeled;

/** Registers the shared sound IDs used by fishing rods and fishing sessions. */
public final class FishingSounds {
    public static final SoundEvent CAST = create("cast");
    public static final SoundEvent SPLASH = create("splash");
    public static final SoundEvent REEL = create("reel");
    public static final SoundEvent REEL_FINISH = create("reel_finish");

    private FishingSounds() {}

    private static SoundEvent create(String name) {
        return SoundEvent.of(new Identifier(Reeled.MOD_ID, "fishing." + name));
    }

    public static void register() {
        for (SoundEvent event : List.of(CAST, SPLASH, REEL, REEL_FINISH)) {
            Registry.register(Registries.SOUND_EVENT, event.getId(), event);
        }
    }
}
