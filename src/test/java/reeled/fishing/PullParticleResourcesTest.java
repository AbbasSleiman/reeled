package reeled.fishing;

import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Verifies the existing pull animation is complete before registering its runtime particle factory. */
final class PullParticleResourcesTest {
    /** The shipped particle definition resolves all twelve transparent frames in their intended order. */
    @Test void pullAnimationHasAllTwelveAtlasFrames() throws Exception {
        try (var stream = getClass().getResourceAsStream("/assets/reeled/particles/fishing_pull.json")) {
            assertNotNull(stream);
            String definition = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            var frames = Pattern.compile("\"(reeled:fishing_pull_\\d+)\"").matcher(definition)
                    .results().map(match -> match.group(1)).toList();
            assertEquals(12, frames.size());
            for (int i = 0; i < frames.size(); i++) {
                assertEquals("reeled:fishing_pull_" + i, frames.get(i));
                var resource = getClass().getResource("/assets/reeled/textures/particle/fishing_pull_" + i + ".png");
                assertNotNull(resource);
                var image = ImageIO.read(resource);
                assertEquals(16, image.getWidth());
                assertEquals(16, image.getHeight());
                assertTrue(image.getColorModel().hasAlpha());
            }
        }
    }
}
