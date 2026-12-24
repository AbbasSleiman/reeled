package reeled.item;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import reeled.artifact.Artifact;
import static org.junit.jupiter.api.Assertions.*;

/** Checks the exact first-wave resource family and removal of conflicting legacy equipment. */
final class SetupResourcesTest {
    /** The recipe accepts three identical insect tags, making any combination/order valid. */
    @Test void fishingBaitUsesExactlyThreeOrdinaryInsectIngredients() throws Exception {
        String recipe = read("/data/reeled/recipes/equipment/fishing_bait.json");
        assertTrue(recipe.contains("minecraft:crafting_shapeless"));
        assertEquals(3, recipe.split("reeled:insects", -1).length - 1);
        String tag = read("/data/reeled/tags/items/insects.json");
        for (String insect : List.of("worm", "cricket", "grub")) assertTrue(tag.contains("reeled:" + insect));
        assertFalse(tag.contains("leech")); assertFalse(tag.contains("firefly"));
        for (String removed : List.of("leech", "firefly", "wooden_bug_net")) {
            assertNull(getClass().getResource("/assets/reeled/models/item/bait/" + removed + ".json"));
        }
        assertNull(getClass().getResource("/data/reeled/recipes/equipment/wooden_bug_net.json"));
    }
    /** Every artifact has supplied art; only the intended nine have recipes. */
    @Test void twelveArtifactsHaveIconsAndTheCorrectRecipePolicy() throws Exception {
        for (Artifact artifact : Artifact.values()) {
            assertNotNull(getClass().getResource("/assets/reeled/textures/item/artifacts/" + artifact.id() + ".png"));
            assertTrue(read("/assets/reeled/models/item/artifacts/" + artifact.id() + ".json").contains("reeled:item/artifacts/" + artifact.id()));
            var recipe = getClass().getResource("/data/reeled/recipes/artifacts/" + artifact.id() + ".json");
            if (artifact.craftable()) assertNotNull(recipe); else assertNull(recipe);
        }
        var patch = javax.imageio.ImageIO.read(getClass().getResource("/assets/reeled/textures/environment/favorable_water_spot.png"));
        assertEquals(64, patch.getWidth()); assertEquals(16 * 64, patch.getHeight());
    }
    /** Reads the shipped resources, not hand-maintained test copies. */
    private String read(String path) throws Exception {
        try (var stream = getClass().getResourceAsStream(path)) { assertNotNull(stream, path); return new String(stream.readAllBytes(), StandardCharsets.UTF_8); }
    }
}
