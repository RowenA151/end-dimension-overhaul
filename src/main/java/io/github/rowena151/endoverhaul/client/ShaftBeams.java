package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.gravity.Push;
import io.github.rowena151.endoverhaul.gravity.Shaft;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/** The thin beam in a tower's shaft ({@link Shaft}), drawn from its crystal to the last floor it reaches: a Lift Pad's, as {@link LiftBeamRenderer} draws it. */
final class ShaftBeams {
    private ShaftBeams() {}

    private static final ResourceLocation BEAM = ResourceLocation.withDefaultNamespace("textures/entity/beacon_beam.png");
    private static final int COLOUR = 0xFFEEE0FF;
    /** Where on its crystal it starts, how far over the last floor it runs, how near its middle the camera is in it, and ticks between looks at how far it reaches. */
    private static final float FROM = 0.75F, OVER = 1.2F, INSIDE = 0.4F;
    private static final int LOOK = 20;

    private record Reach(double top, long when) {}

    private static final Map<BlockPos, Reach> REACHES = new HashMap<>();

    static void register() {
        NeoForge.EVENT_BUS.addListener(ShaftBeams::draw);
    }

    private static void draw(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) return;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || Push.near().isEmpty()) {
            REACHES.clear();
            return;
        }
        long now = level.getGameTime();
        Vec3 cam = e.getCamera().getPosition();
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        boolean any = false;
        for (Push.Beam b : Push.near()) {
            if (!b.shaft()) continue;
            Reach reach = REACHES.get(b.pos());
            if (reach == null || now - reach.when >= LOOK || now < reach.when) {
                double[] stops = Shaft.stops(level, b.pos(), Math.round(b.length()));
                REACHES.put(b.pos(), reach = new Reach(stops[stops.length - 1], now));
            }
            double height = reach.top - b.pos().getY();
            Vec3 foot = Vec3.atBottomCenterOf(b.pos());
            if (height < 1 || Math.hypot(foot.x - cam.x, foot.z - cam.z) < INSIDE || !e.getFrustum().isVisible(new AABB(b.pos()).expandTowards(0, height + OVER, 0))) continue;
            PoseStack pose = e.getPoseStack();
            pose.pushPose();
            pose.translate(b.pos().getX() - cam.x, b.pos().getY() + FROM - cam.y, b.pos().getZ() - cam.z);
            float tall = (float) height + OVER - FROM;
            pose.scale(1, tall / (int) Math.ceil(tall), 1);
            BeaconRenderer.renderBeaconBeam(pose, buffers, BEAM, e.getPartialTick().getGameTimeDeltaPartialTick(false), 0.5F, now, 0, (int) Math.ceil(tall), COLOUR, 0.05F, 0.15F);
            pose.popPose();
            any = true;
        }
        if (!any) return;
        buffers.endBatch(RenderType.beaconBeam(BEAM, false));
        buffers.endBatch(RenderType.beaconBeam(BEAM, true));
    }
}
