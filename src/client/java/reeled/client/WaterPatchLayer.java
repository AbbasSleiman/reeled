package reeled.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;

/** A color-only water overlay: depth-tested against terrain, but never writes depth over water or entities. */
final class WaterPatchLayer {
    static final RenderLayer LAYER = new RenderLayer("reeled_water_tint", VertexFormats.POSITION_COLOR,
            VertexFormat.DrawMode.QUADS, 8192, false, true, WaterPatchLayer::begin, WaterPatchLayer::end) {};
    private WaterPatchLayer() {}

    /** Faint white blends with the already-rendered water, preserving its actual biome color and animation. */
    private static void begin() {
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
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
