package reeled.rod;

import reeled.fishing.RodType;

/** Material colors and relative ribbon width, independent of client rendering state. */
public record FishingLineStyle(int edge, int thread, int glint, float width) {
    private static final FishingLineStyle STRING = new FishingLineStyle(0x858585, 0xd8d8d8, 0xffffff, 1.0f);
    private static final FishingLineStyle BLAZE = new FishingLineStyle(0xb85c12, 0xffb52e, 0xffef9b, 1.65f);

    /** All ordinary rods use neutral string; Netherite alone uses thicker golden blaze-colored cord. */
    public static FishingLineStyle of(RodType rod) {
        return rod == RodType.NETHERITE ? BLAZE : STRING;
    }
}
