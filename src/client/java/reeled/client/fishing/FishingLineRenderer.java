package reeled.client.fishing;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import reeled.fishing.FishingPackets;
import reeled.client.rod.RodVisuals;

/** Draws and animates the client fishing line using the vanilla rod and bobber attachment points. */
public final class FishingLineRenderer {
    public static final RenderLayer LAYER = RenderLayer.getEntityCutoutNoCull(
            new Identifier("minecraft", "textures/misc/white.png"), false);

    private static final int SEGMENTS = 24;
    private static final double MAX_SLACK_SAG = 0.85;
    private static final double TIGHT_SAG_RATIO = 0.055;
    private static final double MAX_SWAY = 0.045;
    private static final double WIDTH_PER_CAMERA_BLOCK = 0.0032;
    private static final double MIN_HALF_WIDTH = 0.002;
    private static final double MAX_HALF_WIDTH = 0.045;
    private static final double SMALL_VECTOR_SQUARED = 1e-8;
    private static final Vec3d UP = new Vec3d(0.0, 1.0, 0.0);
    private static final Vec3d EAST = new Vec3d(1.0, 0.0, 0.0);

    // Only the local cast has fight snapshots. Other casts use the same ribbon with a gentle idle sag.
    private static int localBobberId = -1;
    private static float previousTautness;
    private static float tautness;

    private FishingLineRenderer() {}

    static void tickLocalLine(int bobberId, boolean reeling, int tension) {
        if (localBobberId != bobberId) {
            clearLocalLine();
            localBobberId = bobberId;
        }

        // Input gives immediate feedback. Server tension subtly affects the curve even as the player lets go.
        float load = MathHelper.clamp((float) tension / FishingPackets.METER_MAX, 0.0f, 1.0f);
        float target = reeling ? MathHelper.lerp(load, 0.88f, 1.0f) : load * 0.16f;
        previousTautness = tautness;
        tautness = MathHelper.lerp(reeling ? 0.44f : 0.32f, tautness, target);
    }

    static void clearLocalLine() {
        localBobberId = -1;
        previousTautness = 0.0f;
        tautness = 0.0f;
    }

    /** Receives the vanilla offset from the bobber attachment point to the held rod. */
    public static void draw(FishingBobberEntity bobber, float x, float y, float z, VertexConsumer buffer,
                            MatrixStack.Entry entry, float tickDelta, int light, double bobberHeave) {
        Vec3d offset = new Vec3d(x, y, z);
        if (offset.lengthSquared() < SMALL_VECTOR_SQUARED) {
            return;
        }
        float tightness = bobber.getId() == localBobberId
                ? MathHelper.lerp(tickDelta, previousTautness, tautness) : 0.0f;
        double time = bobber.age + tickDelta;
        Vec3d camera = MinecraftClient.getInstance().gameRenderer.getCamera().getPos()
                .subtract(bobber.getLerpedPos(tickDelta));
        Curve curve = new Curve(offset, tightness, time, bobberHeave);
        RodVisuals palette = RodVisuals.of(bobber);
        double glintPosition = (time / 28.0) % 1.0;

        // Sample the curve in order so adjacent quads share an edge. A strip on each side gives the twine a highlight.
        Vec3d previous = curve.point(0.0);
        Vec3d center = curve.point(1.0 / SEGMENTS);
        Section last = section(previous, center.subtract(previous), camera, Vec3d.ZERO,
                threadColor(palette, 0.0, glintPosition, tightness), palette.width());
        for (int segment = 1; segment <= SEGMENTS; segment++) {
            double progress = (double) segment / SEGMENTS;
            Vec3d next = segment == SEGMENTS ? center : curve.point((double) (segment + 1) / SEGMENTS);
            Section current = section(center, next.subtract(previous), camera, last.side(),
                    threadColor(palette, progress, glintPosition, tightness), palette.width());
            drawSegment(buffer, entry, light, last, current, palette.edge());
            last = current;
            previous = center;
            center = next;
        }
    }

    private static Section section(Vec3d center, Vec3d tangent, Vec3d camera, Vec3d previousSide, int color, float width) {
        Vec3d towardCamera = camera.subtract(center);
        Vec3d side = tangent.crossProduct(towardCamera);
        if (side.lengthSquared() < SMALL_VECTOR_SQUARED) {
            // Looking directly down the line leaves no camera-facing perpendicular. Keep a stable cross section.
            side = tangent.crossProduct(UP);
            if (side.lengthSquared() < SMALL_VECTOR_SQUARED) {
                side = tangent.crossProduct(EAST);
            }
        }
        double halfWidth = MathHelper.clamp(towardCamera.length() * WIDTH_PER_CAMERA_BLOCK,
                MIN_HALF_WIDTH, MAX_HALF_WIDTH) * width;
        side = side.normalize().multiply(side.dotProduct(previousSide) < 0.0 ? -halfWidth : halfWidth);
        return new Section(center.subtract(side), center, center.add(side), side, color);
    }

    private static int threadColor(RodVisuals palette, double progress, double glintPosition, float tightness) {
        double glint = Math.max(0.0, 1.0 - Math.abs(progress - glintPosition) * 9.0) * tightness * 0.65;
        int red = (int) MathHelper.lerp(glint, palette.thread() >> 16, palette.glint() >> 16);
        int green = (int) MathHelper.lerp(glint, (palette.thread() >> 8) & 255, (palette.glint() >> 8) & 255);
        int blue = (int) MathHelper.lerp(glint, palette.thread() & 255, palette.glint() & 255);
        return red << 16 | green << 8 | blue;
    }

    private static void drawSegment(VertexConsumer buffer, MatrixStack.Entry entry, int light, Section a, Section b, int edgeColor) {
        vertex(buffer, entry, light, a.left(), edgeColor);
        vertex(buffer, entry, light, a.center(), a.color());
        vertex(buffer, entry, light, b.center(), b.color());
        vertex(buffer, entry, light, b.left(), edgeColor);
        vertex(buffer, entry, light, a.center(), a.color());
        vertex(buffer, entry, light, a.right(), edgeColor);
        vertex(buffer, entry, light, b.right(), edgeColor);
        vertex(buffer, entry, light, b.center(), b.color());
    }

    private static void vertex(VertexConsumer buffer, MatrixStack.Entry entry, int light, Vec3d point, int color) {
        buffer.vertex(entry.getPositionMatrix(), (float) point.x, (float) point.y, (float) point.z)
                .color(color >> 16, (color >> 8) & 255, color & 255, 255)
                .texture(0.5f, 0.5f).overlay(OverlayTexture.DEFAULT_UV).light(light)
                .normal(entry.getNormalMatrix(), 0.0f, 1.0f, 0.0f).next();
    }

    private record Section(Vec3d left, Vec3d center, Vec3d right, Vec3d side, int color) {}

    /** A sagging curve with a small sideways ripple, both anchored at the original endpoints. */
    private static final class Curve {
        private final Vec3d offset;
        private final Vec3d crosswind;
        private final double sag;
        private final double waveTime;
        private final double bobberHeave;

        private Curve(Vec3d offset, float tightness, double time, double bobberHeave) {
            this.offset = offset;
            this.bobberHeave = bobberHeave;
            double span = offset.horizontalLength();
            double sway = Math.min(MAX_SWAY, span * 0.018) * (1.0 - tightness);
            crosswind = span == 0.0 ? Vec3d.ZERO : new Vec3d(-offset.z / span * sway, 0.0, offset.x / span * sway);
            sag = Math.min(MAX_SLACK_SAG, span * 0.095) * MathHelper.lerp(tightness, 1.0, TIGHT_SAG_RATIO);
            waveTime = time * 0.22;
        }

        private Vec3d point(double progress) {
            // This envelope is zero at both attachments and peaks halfway across the cast.
            double envelope = 4.0 * progress * (1.0 - progress);
            double sway = envelope * Math.sin(waveTime - progress * 7.0);
            return new Vec3d(offset.x * progress + crosswind.x * sway,
                    BobberMotion.LINE_HEIGHT + offset.y * progress + bobberHeave * (1 - progress) - envelope * sag,
                    offset.z * progress + crosswind.z * sway);
        }
    }
}
