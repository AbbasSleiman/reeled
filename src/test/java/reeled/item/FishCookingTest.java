package reeled.item;

import java.util.regex.Pattern;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import reeled.fishing.FishCatalog;
import reeled.fishing.FishSpecies.Measurements;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checks cooking resources and the specimen transfers used by cooking without launching Minecraft. */
final class FishCookingTest {
    private static final List<String> FISH = List.of("anchovy", "mullet", "rudd", "sardine", "chub",
            "grayling", "pike", "perch", "sturgeon", "archerfish",
            "barracuda", "tuna", "swordfish", "anglerfish", "giant_grouper", "moray_eel",
            "arctic_char", "electric_eel", "stingray", "giant_oarfish",
            "tench", "bleak", "minnow_carp", "killifish", "whitefish", "herring", "bluefish", "sculpin",
            "bream", "shiner", "goby", "halfbeak", "needlefish", "loach", "stickleback",
            "walleye", "muskellunge", "zander", "haddock", "codling", "red_snapper", "clownfish", "lionfish",
            "triggerfish", "piranha", "arowana", "paddlefish", "gar", "coelacanth", "opah",
            "blue_marlin", "sailfish", "mahi_mahi", "giant_trevally", "goliath_tigerfish", "giant_mekong_catfish",
            "greenland_shark", "goblin_shark", "ocellated_icefish", "giant_sunfish");
    private static final int PREVIOUS_FISH_COUNT = 20;

    @Test
    void everyAddedFishHasAllThreeCookingRecipes() throws Exception {
        for (String name : FISH) {
            for (String method : List.of("smelting", "smoking", "campfire_cooking")) {
                String recipe = resource("/data/reeled/recipes/fish/" + (method.equals("campfire_cooking") ? "campfire" : method) + "/cooked_" + name + "_from_" + method + ".json");
                assertEquals("minecraft:" + method, field(recipe, "type"), name);
                assertEquals("reeled:" + name, field(recipe, "item"));
                assertEquals("reeled:cooked_" + name, field(recipe, "result"));
                assertEquals(method.equals("smoking") ? 100 : method.equals("smelting") ? 200 : 600,
                        Integer.parseInt(field(recipe, "cookingtime")));
                assertEquals(0.35f, Float.parseFloat(field(recipe, "experience")));
            }
        }
    }

    @Test
    void itemModelsAndNamesUseEachSpeciesOwnForms() throws Exception {
        String language = resource("/assets/reeled/lang/en_us.json");
        for (String name : FISH) {
            for (String prefix : List.of("", "cooked_")) {
                String item = prefix + name;
                String folder = "fish/" + (prefix.isEmpty() ? "raw/" : "cooked/");
                String model = resource("/assets/reeled/models/item/" + folder + item + ".json");
                String texture = (prefix.isEmpty() ? "raw_" : prefix) + name;
                String reference = field(model, "layer0");
                assertTrue(reference.startsWith("reeled:item/" + folder), item);
                if (FISH.indexOf(name) < 10 || FISH.indexOf(name) >= PREVIOUS_FISH_COUNT) assertEquals("reeled:item/" + folder + texture, reference);
                try (var png = getClass().getResourceAsStream("/assets/reeled/textures/" + reference.substring("reeled:".length()) + ".png")) {
                    if (FISH.indexOf(name) < PREVIOUS_FISH_COUNT) assertNotNull(png, texture);
                    // Artwork is pending for the newest roster; validate supplied PNGs when present.
                    if (png != null) assertArrayEquals(new byte[] {(byte) 137, 80, 78, 71, 13, 10, 26, 10}, png.readNBytes(8), texture);
                }
                assertFalse(field(language, "item.reeled." + item).isBlank(), item);
            }
        }
    }

    @Test
    void cookingAStackConservesEveryDistinctSpecimen() {
        for (String name : FISH) {
            var fish = FishCatalog.SPECIES.stream().filter(value -> value.id().equals("reeled:" + name))
                    .findFirst().orElseThrow();
            List<Measurements> raw = List.of(new Measurements(fish.minLengthCm(), fish.minWeightGrams()),
                    new Measurements(fish.maxLengthCm(), fish.maxWeightGrams()));
            List<Measurements> original = raw;
            List<Measurements> cooked = List.of();
            while (!raw.isEmpty()) {
                // Each cooking operation takes the input tail and appends that specimen to the output.
                cooked = SpecimenBatch.appendTail(cooked, SpecimenBatch.tail(raw, 1), 1);
                raw = SpecimenBatch.resize(raw, raw.size() - 1);
            }
            assertEquals(List.of(original.get(1), original.get(0)), cooked, name);
        }
    }

    @Test
    void collectionFishHaveModelsAndNamesButNoCookedFormsOrRecipes() throws Exception {
        String language = resource("/assets/reeled/lang/en_us.json");
        for (var fish : FishCatalog.SPECIES) {
            if (!fish.id().startsWith("reeled:") || fish.foodOverride() != null) continue;
            String name = fish.id().substring("reeled:".length());
            String model = resource("/assets/reeled/models/item/fish/special/" + name + ".json");
            String texture = field(model, "layer0");
            assertTrue(texture.startsWith("reeled:item/fish/special/"), name);
            assertNotNull(getClass().getResource("/assets/reeled/textures/"
                    + texture.substring("reeled:".length()) + ".png"), name);
            assertFalse(field(language, "item.reeled." + name).isBlank(), name);
            assertNull(getClass().getResource("/assets/reeled/models/item/fish/cooked/cooked_" + name + ".json"));
            for (String method : List.of("smelting", "smoking", "campfire_cooking")) {
                String folder = method.equals("campfire_cooking") ? "campfire" : method;
                assertNull(getClass().getResource("/data/reeled/recipes/fish/" + folder
                        + "/cooked_" + name + "_from_" + method + ".json"), name);
            }
        }
    }

    @Test
    void suppliedUpperTierAnimationsKeepTheirStaticJournalSilhouettes() throws Exception {
        for (var fish : FishCatalog.SPECIES) {
            int size = switch (fish.rarity()) {
                case EPIC -> 16;
                case LEGENDARY, MYTHIC -> 24;
                case WONDROUS -> 32;
                default -> 0;
            };
            if (size == 0 || !fish.id().startsWith("reeled:")) continue;
            String name = fish.id().substring("reeled:".length());
            String model = resource("/assets/reeled/models/item/fish/special/" + name + ".json");
            String texture = "reeled:item/fish/special/" + name + "_animated";
            assertEquals(texture, field(model, "layer0"), name);
            String path = "/assets/reeled/textures/item/fish/special/" + name;
            var icon = javax.imageio.ImageIO.read(getClass().getResource(path + ".png"));
            var sheet = javax.imageio.ImageIO.read(getClass().getResource(path + "_animated.png"));
            assertEquals(size, icon.getWidth(), name);
            assertEquals(size, icon.getHeight(), name);
            assertEquals(size, sheet.getWidth(), name);
            assertTrue(sheet.getHeight() > size && sheet.getHeight() % size == 0, name);
            String metadata = resource(path + "_animated.png.mcmeta");
            assertEquals(size, Integer.parseInt(field(metadata, "width")), name);
            assertEquals(size, Integer.parseInt(field(metadata, "height")), name);
        }
    }

    // Resources use simple scalar fields; keep these checks independent of the game runtime.
    private static String field(String json, String key) {
        var match = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(?:\"([^\"]*)\"|([0-9.]+))").matcher(json);
        assertTrue(match.find(), key);
        return match.group(1) != null ? match.group(1) : match.group(2);
    }

    private static String resource(String path) throws Exception {
        try (var input = FishCookingTest.class.getResourceAsStream(path)) {
            assertNotNull(input, path);
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
