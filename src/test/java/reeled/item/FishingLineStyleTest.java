package reeled.item;

import org.junit.jupiter.api.Test;
import reeled.fishing.RodType;
import reeled.rod.FishingLineStyle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ensures rod body colors cannot accidentally tint string or erase Netherite's thicker blaze cord. */
final class FishingLineStyleTest {
    /** All string recipes share the same neutral line and ordinary thickness. */
    @Test
    void ordinaryRodsUseTheSameNeutralString() {
        FishingLineStyle string = FishingLineStyle.of(RodType.BASIC);
        assertEquals(string.thread() >> 16, string.thread() & 255);
        assertEquals(1.0f, string.width());
        for (RodType rod : RodType.values()) {
            if (rod != RodType.NETHERITE) assertEquals(string, FishingLineStyle.of(rod));
        }
    }

    /** Only Netherite receives orange-gold color and the deliberately wider ribbon. */
    @Test
    void netheriteUsesAThickerBlazeColoredLine() {
        FishingLineStyle blaze = FishingLineStyle.of(RodType.NETHERITE);
        assertNotEquals(FishingLineStyle.of(RodType.BASIC).thread(), blaze.thread());
        assertEquals(1.65f, blaze.width());
        assertTrue((blaze.thread() >> 16) > ((blaze.thread() >> 8) & 255));
        assertTrue(((blaze.thread() >> 8) & 255) > (blaze.thread() & 255));
    }
}
