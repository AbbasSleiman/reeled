package reeled.item;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/** Checks the new rods' recipes, cast models, supplied textures, and translated names as one resource family. */
final class RodResourcesTest {
    /** Removed specialty items must not retain recipes or loadable inventory models. */
    @Test
    void specialtyRecipesAndModelsAreRemoved() {
        for (String old : List.of("rainforest_rod", "riverwood_rod", "deepwater_rod")) {
            assertNull(getClass().getResource("/data/reeled/recipes/equipment/" + old + ".json"));
            assertNull(getClass().getResource("/assets/reeled/models/item/rods/" + old + ".json"));
        }
    }

    /** Tier palettes must preserve the shared float silhouette and neutral metal hook exactly. */
    @Test
    void bobberPalettesPreserveTheSharedSilhouetteAndHook() throws Exception {
        var base = ImageIO.read(getClass().getResource("/assets/reeled/textures/entity/bobber/iron_fishing_rod.png"));
        for (String tier : List.of("copper", "gold", "diamond", "netherite")) {
            var image = ImageIO.read(getClass().getResource("/assets/reeled/textures/entity/bobber/" + tier + "_fishing_rod.png"));
            assertEquals(16, image.getWidth());
            assertEquals(16, image.getHeight());
            assertNotEquals(base.getRGB(7, 6), image.getRGB(7, 6), "Each tier needs its own material color");
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    assertEquals(base.getRGB(x, y) >>> 24, image.getRGB(x, y) >>> 24);
                    if (y >= 12) assertEquals(base.getRGB(x, y), image.getRGB(x, y));
                }
            }
        }
    }

    /** Every added tier must have a recipe and renderable cast/uncast artwork. */
    @Test
    void everyNewTierHasItsCompleteResourceFamily() throws Exception {
        String language = resource("/assets/reeled/lang/en_us.json");
        for (String tier : List.of("copper", "gold", "diamond", "netherite")) {
            String id = tier + "_fishing_rod";
            String recipe = resource("/data/reeled/recipes/equipment/" + id + ".json");
            assertTrue(recipe.contains("reeled:" + id));
            assertTrue(language.contains("\"item.reeled." + id + "\""));
            for (String suffix : List.of("", "_cast")) {
                String name = id + suffix;
                String model = resource("/assets/reeled/models/item/rods/" + name + ".json");
                assertTrue(model.contains("reeled:item/rods/" + name));
                assertNotNull(getClass().getResource("/assets/reeled/textures/item/rods/" + name + ".png"));
            }
            assertTrue(resource("/assets/reeled/models/item/rods/" + id + ".json").contains("reeled:cast"));
        }
    }

    /** Netherite uses three Blaze Rods, one Netherite Ingot, and Gold Nuggets in both string slots. */
    @Test
    void netheriteRecipeUsesGoldNuggetsInTheStringPositions() throws Exception {
        String recipe = resource("/data/reeled/recipes/equipment/netherite_fishing_rod.json");
        var pattern = Pattern.compile("\"pattern\"\\s*:\\s*\\[([^]]*)]", Pattern.DOTALL).matcher(recipe);
        assertTrue(pattern.find());
        String cells = pattern.group(1).replaceAll("[\\s\",]", "");
        assertEquals(6, cells.length());
        assertEquals(3, cells.chars().filter(cell -> cell == 'B').count());
        assertEquals(1, cells.chars().filter(cell -> cell == 'N').count());
        assertEquals(2, cells.chars().filter(cell -> cell == 'G').count());
        var rows = Pattern.compile("\"([^\"]{3})\"").matcher(pattern.group(1));
        assertTrue(rows.find());
        assertEquals("N B", rows.group(1));
        assertTrue(rows.find());
        assertEquals(" BG", rows.group(1));
        assertTrue(rows.find());
        assertEquals("B G", rows.group(1));
        assertTrue(recipe.contains("minecraft:blaze_rod"));
        assertTrue(recipe.contains("minecraft:netherite_ingot"));
        assertTrue(recipe.contains("minecraft:gold_nugget"));
    }

    /** Reads packaged runtime resources, rather than a separate test copy. */
    private String resource(String path) throws Exception {
        try (var stream = getClass().getResourceAsStream(path)) {
            assertNotNull(stream, path);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
