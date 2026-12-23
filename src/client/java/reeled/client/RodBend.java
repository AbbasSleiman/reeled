package reeled.client;

import java.util.function.Consumer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import reeled.fishing.FishingPackets;
import reeled.fishing.RodCast;

/** Deforms the upper part of the local angler's held rod without changing its texture or model asset. */
public final class RodBend {
    private static final float[] TIP_JOINTS = {0.46f, 0.5f, 0.5625f, 0.625f, 0.6875f, 0.75f, 0.8125f, 0.875f, 0.9375f};
    private static final float RESPONSE = 0.45f;
    private static final float MAX_COMPRESSION = 2f / 16f;
    private static int bobberId = -1;
    private static float previous;
    private static float current;

    private RodBend() {}

    static void tick(int id, int tension) {
        if (id != bobberId) clear();
        bobberId = id;
        previous = current;
        float target = MathHelper.clamp(tension / (float) FishingPackets.METER_MAX, 0, 1);
        // Restore the old response timing without the forward mesh bend.
        current = MathHelper.lerp(RESPONSE, current, target);
    }

    static void clear() {
        bobberId = -1;
        previous = current = 0;
    }

    public static float amount(LivingEntity holder, ItemStack stack) {
        var client = MinecraftClient.getInstance();
        if (holder == null || holder != client.player || client.player.fishHook == null
                || client.player.fishHook.getId() != bobberId
                || !(client.player.fishHook instanceof RodCast cast)
                || client.player.getStackInHand(cast.reeled$rodHand()) != stack) return 0;
        return MathHelper.lerp(client.getTickDelta(), previous, current);
    }

    /** Splits the sprite into rows so its upper pixels compress toward the fixed grip under tension. */
    public static void emit(BakedQuad quad, float amount, Consumer<BakedQuad> output) {
        int[] vertices = quad.getVertexData();
        int stride = vertices.length / 4;
        int zero = coordinate(vertices, 0, 1) == coordinate(vertices, stride, 1) ? 1 : 0;
        int a = zero * stride;
        int b = ((zero + 1) % 4) * stride;
        int c = ((zero + 2) % 4) * stride;
        int d = ((zero + 3) % 4) * stride;
        float low = coordinate(vertices, a, 1);
        float high = coordinate(vertices, b, 1);
        if (Math.max(Math.max(low, high), Math.max(coordinate(vertices, c, 1), coordinate(vertices, d, 1)))
                <= TIP_JOINTS[0]) {
            output.accept(quad);
            return;
        }

        if (low == high || low != coordinate(vertices, d, 1) || high != coordinate(vertices, c, 1)) {
            int[] bent = vertices.clone();
            for (int offset = 0; offset < bent.length; offset += stride) bend(bent, offset, amount);
            output.accept(copy(quad, bent));
            return;
        }

        float from = 0;
        for (int i = 0; i < TIP_JOINTS.length; i++) {
            float joint = TIP_JOINTS[high > low ? i : TIP_JOINTS.length - 1 - i];
            float to = (joint - low) / (high - low);
            if (to > from && to < 1) {
                emitSlice(quad, output, amount, a, b, c, d, stride, from, to);
                from = to;
            }
        }
        emitSlice(quad, output, amount, a, b, c, d, stride, from, 1);
    }

    private static void emitSlice(BakedQuad quad, Consumer<BakedQuad> output, float amount,
                                  int a, int b, int c, int d, int stride, float from, float to) {
        int[] original = quad.getVertexData();
        int[] slice = new int[original.length];
        interpolate(original, a, b, slice, 0, stride, from, amount);
        interpolate(original, a, b, slice, stride, stride, to, amount);
        interpolate(original, d, c, slice, 2 * stride, stride, to, amount);
        interpolate(original, d, c, slice, 3 * stride, stride, from, amount);
        output.accept(copy(quad, slice));
    }

    private static void interpolate(int[] original, int a, int b, int[] slice, int offset,
                                    int stride, float t, float amount) {
        System.arraycopy(original, a, slice, offset, stride);
        // The baked block format stores XYZ at 0–2 and texture UV at 4–5.
        for (int i = 0; i <= 5; i++) {
            if (i != 3) {
                slice[offset + i] = Float.floatToRawIntBits(MathHelper.lerp(t,
                        coordinate(original, a, i), coordinate(original, b, i)));
            }
        }
        bend(slice, offset, amount);
    }

    private static float coordinate(int[] data, int offset, int axis) {
        return Float.intBitsToFloat(data[offset + axis]);
    }

    private static void bend(int[] data, int offset, float amount) {
        float y = coordinate(data, offset, 1);
        float tip = MathHelper.clamp((y - TIP_JOINTS[0]) / (1 - TIP_JOINTS[0]), 0, 1);
        float compression = MAX_COMPRESSION * amount * tip * tip;
        // Move the diagonal rod's upper pixel rows toward its grip in the original sprite plane.
        // UVs and depth stay unchanged: pixels bunch together instead of swinging the rod forward.
        data[offset] = Float.floatToRawIntBits(coordinate(data, offset, 0) - compression);
        data[offset + 1] = Float.floatToRawIntBits(y - compression);
    }

    private static BakedQuad copy(BakedQuad original, int[] vertices) {
        return new BakedQuad(vertices, original.getColorIndex(), original.getFace(), original.getSprite(), original.hasShade());
    }
}
