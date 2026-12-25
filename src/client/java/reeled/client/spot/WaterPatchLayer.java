package reeled.client.spot;

import static net.minecraft.screen.PlayerScreenHandler.BLOCK_ATLAS_TEXTURE;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.texture.MissingSprite;
import net.minecraft.client.texture.Sprite;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/** Animated sprites from the block atlas, drawn as one translucent batch above the water. */
final class WaterPatchLayer {
    static final RenderLayer LAYER = new RenderLayer("reeled_water_patch", VertexFormats.POSITION_TEXTURE_COLOR,
            VertexFormat.DrawMode.QUADS, 8192, false, true, WaterPatchLayer::begin, WaterPatchLayer::end) {};
    private static final float FRAME_HALF_SIZE = 32;
    private static final int OPACITY = 230;
    private static final int BUBBLE_RANGE = 32;
    private static final Identifier BUBBLE_ART = new Identifier("reeled", "environment/favorable_water_bubble/bubble");
    private static final Identifier VANILLA_BUBBLE = new Identifier("minecraft", "particle/bubble");

    // Furthest painted pixel from the frame center, rounded up across all animation frames.
    private static final Style SMALL = new Style("small", 17);
    private static final Style RIPPLE = new Style("", 28);
    private static final Style EDDY = new Style("eddy", 25);
    private static final Style POOL = new Style("pool", 31);
    private static final Style LONG = new Style("long", 33);

    private record Style(Identifier sprite, int paintedRadius) {
        private Style(String variant, int paintedRadius) {
            this(new Identifier("reeled", "environment/favorable_water_spot"
                    + (variant.isEmpty() ? "" : "_" + variant)), paintedRadius);
        }
    }

    private WaterPatchLayer() {}

    /** Maps the painted area of each sprite to the patch radius, accounting for the transparent padding. */
    static void draw(VertexConsumer buffer, WorldRenderContext context, Vec3d relative, float radius, int seed) {
        Style style = style(radius, seed);
        var atlas = MinecraftClient.getInstance().getSpriteAtlas(BLOCK_ATLAS_TEXTURE);
        var sprite = atlas.apply(style.sprite());
        float extent = radius * FRAME_HALF_SIZE / style.paintedRadius();

        var matrices = context.matrixStack();
        matrices.push();
        matrices.translate(relative.x, relative.y, relative.z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(((seed >>> 1) & 3) * 90));
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        vertex(buffer, matrix, -extent, -extent, sprite.getMinU(), sprite.getMinV());
        vertex(buffer, matrix, -extent, extent, sprite.getMinU(), sprite.getMaxV());
        vertex(buffer, matrix, extent, extent, sprite.getMaxU(), sprite.getMaxV());
        vertex(buffer, matrix, extent, -extent, sprite.getMaxU(), sprite.getMinV());
        matrices.pop();
        if (relative.lengthSquared() > BUBBLE_RANGE * BUBBLE_RANGE) return;
        Sprite bubble = atlas.apply(BUBBLE_ART);
        if (bubble.getContents().getId().equals(MissingSprite.getMissingSpriteId())) bubble = atlas.apply(VANILLA_BUBBLE);
        drawBubbles(buffer, context, relative, radius, seed, bubble);
    }

    /** Staggers short rises and fades in the same batch without spawning particle entities. */
    private static void drawBubbles(VertexConsumer buffer, WorldRenderContext context, Vec3d relative,
                                    float radius, int seed, Sprite sprite) {
        var matrices = context.matrixStack();
        long time = context.world().getTime();
        int count = radius >= 2.2f ? 5 : 3;
        for (int i = 0; i < count; i++) {
            int period = 35 + i * 4;
            float phase = (Math.floorMod(time + seed + i * 13L, period) + context.tickDelta()) / period;
            double angle = (seed & 255) * 0.04 + i * 2.4 + phase * 0.35;
            double distance = radius * (0.26 + i % 3 * 0.14);
            float size = 0.045f + phase * 0.025f;
            int opacity = (int) (190 * Math.sin(phase * Math.PI));
            matrices.push();
            matrices.translate(relative.x + Math.cos(angle) * distance, relative.y + phase * 0.38,
                    relative.z + Math.sin(angle) * distance);
            matrices.multiply(context.camera().getRotation());
            Matrix4f matrix = matrices.peek().getPositionMatrix();
            bubbleVertex(buffer, matrix, -size, size, sprite.getMinU(), sprite.getMinV(), opacity);
            bubbleVertex(buffer, matrix, -size, -size, sprite.getMinU(), sprite.getMaxV(), opacity);
            bubbleVertex(buffer, matrix, size, -size, sprite.getMaxU(), sprite.getMaxV(), opacity);
            bubbleVertex(buffer, matrix, size, size, sprite.getMaxU(), sprite.getMinV(), opacity);
            matrices.pop();
        }
    }

    private static void bubbleVertex(VertexConsumer buffer, Matrix4f matrix, float x, float y, float u, float v, int opacity) {
        buffer.vertex(matrix, x, y, 0).texture(u, v).color(255, 255, 255, opacity).next();
    }

    private static Style style(float radius, int seed) {
        if (radius < 1.6f) return SMALL;
        if (radius < 2.2f) return (seed & 1) == 0 ? RIPPLE : EDDY;
        return (seed & 1) == 0 ? POOL : LONG;
    }

    private static void vertex(VertexConsumer buffer, Matrix4f matrix, float x, float z, float u, float v) {
        buffer.vertex(matrix, x, 0, z).texture(u, v).color(255, 255, 255, OPACITY).next();
    }

    /** The sprite's alpha keeps the biome's water color and motion visible through the overlay. */
    private static void begin() {
        RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
        RenderSystem.setShaderTexture(0, BLOCK_ATLAS_TEXTURE);
        RenderSystem.enableBlend();
        // Preserve framebuffer alpha too: low-opacity tint must not become a hole in a later composite pass.
        RenderSystem.blendFuncSeparate(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SrcFactor.ZERO, GlStateManager.DstFactor.ONE);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
    }

    /** Restore the normal world-render defaults after this single overlay draw. */
    private static void end() {
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }
}
