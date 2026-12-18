package reeled.client;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** Draws visible bobber lines after held items have supplied their animated tip positions. */
public final class FishingLineRenderPass {
    private static final List<VisibleLine> lines = new ArrayList<>();
    private static final Map<FishingBobberEntity, Vec3d> worldTips = new IdentityHashMap<>();
    private static final Matrix4f viewToWorld = new Matrix4f();
    private static final Matrix4f clipToWorld = new Matrix4f();
    private static Vec3d camera = Vec3d.ZERO;
    private static long frame;
    private static boolean renderingEntities;
    private static HandTip handTip;

    private FishingLineRenderPass() {}

    static void register() {
        WorldRenderEvents.BEFORE_ENTITIES.register(context -> {
            frame++;
            lines.clear();
            worldTips.clear();
            camera = context.camera().getPos();
            Matrix4f view = context.matrixStack().peek().getPositionMatrix();
            viewToWorld.set(view).invert();
            clipToWorld.set(context.projectionMatrix()).mul(view).invert();
            renderingEntities = true;
        });
        WorldRenderEvents.AFTER_ENTITIES.register(FishingLineRenderPass::draw);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            lines.clear();
            worldTips.clear();
            handTip = null;
            renderingEntities = false;
        });
    }

    static void captureTip(FishingBobberEntity bobber, boolean firstPerson, Vector3f tip) {
        if (firstPerson) {
            // Minecraft renders the first-person hand after the world, with a separate field of view.
            Vector4f clip = RenderSystem.getProjectionMatrix().transform(new Vector4f(tip, 1));
            handTip = clip.w > 0 ? new HandTip(bobber, frame, clip) : null;
        } else if (renderingEntities) {
            Vector3f relative = viewToWorld.transformPosition(tip, new Vector3f());
            worldTips.put(bobber, camera.add(relative.x, relative.y, relative.z));
        }
    }

    public static void queue(FishingBobberEntity bobber, float x, float y, float z, int light) {
        if (renderingEntities) {
            lines.add(new VisibleLine(bobber, new Vec3d(x, y, z), light));
        }
    }

    private static void draw(WorldRenderContext context) {
        renderingEntities = false;
        MatrixStack matrices = context.matrixStack();
        for (VisibleLine line : lines) {
            FishingBobberEntity bobber = line.bobber();
            Vec3d origin = bobber.getLerpedPos(context.tickDelta());
            Vec3d tip = worldTips.get(bobber);
            if (tip == null && context.camera().getFocusedEntity() == bobber.getPlayerOwner()
                    && !context.camera().isThirdPerson() && handTip != null
                    && handTip.bobber() == bobber && handTip.frame() == frame - 1) {
                // Unproject the last drawn hand tip through the current world camera to align both passes on screen.
                Vector4f world = clipToWorld.transform(new Vector4f(handTip.clip()));
                if (Math.abs(world.w) > 1.0e-6f) {
                    tip = camera.add(world.x / world.w, world.y / world.w, world.z / world.w);
                }
            }
            Vec3d offset = tip == null ? line.vanillaOffset()
                    : tip.subtract(origin).subtract(0, FishingLineRenderer.BOBBER_ATTACHMENT_HEIGHT, 0);

            VertexConsumer buffer = context.consumers().getBuffer(FishingLineRenderer.LAYER);
            matrices.push();
            matrices.translate(origin.x - camera.x, origin.y - camera.y, origin.z - camera.z);
            FishingLineRenderer.draw(bobber, offset, buffer, matrices.peek(), context.tickDelta(), line.light());
            matrices.pop();
        }
        lines.clear();
        worldTips.clear();
    }

    private record VisibleLine(FishingBobberEntity bobber, Vec3d vanillaOffset, int light) {}

    private record HandTip(FishingBobberEntity bobber, long frame, Vector4f clip) {}
}
