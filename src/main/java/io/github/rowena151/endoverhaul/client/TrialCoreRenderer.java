package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.anim.TrialPose;
import io.github.rowena151.endoverhaul.anim.TrialPose.CoreLook;
import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Draws a Trial Core's crystal, shutters and lights as the local player should read them (see {@link TrialPose}): windows
 * open on a cyan crystal when they can start it, brighter and spinning while a trial runs (lilac when keyed), shuttered
 * behind a gold seal when they have won it, shuttered and dark after a failed run. The lamps along the base are its waves.
 * Its arena's traps are drawn with it ({@link DungeonHazardRenderer}).
 */
public class TrialCoreRenderer implements BlockEntityRenderer<TrialCoreBlockEntity> {
    public TrialCoreRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(TrialCoreBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = be.getLevel();
        if (level == null) return;
        long now = level.getGameTime();
        float time = ((now % 480_000L) + partialTick) / 20F;
        UUID viewer = Minecraft.getInstance().player == null ? null : Minecraft.getInstance().player.getUUID();
        CoreLook look = be.look(viewer, now);
        TrialPose.State s = be.drawn;
        boolean fighting = look == CoreLook.FIGHTING;
        s.core(look, fighting && be.run().keyed(), time);
        float halo = fighting ? 0.42F + 0.16F * (float) Math.sin(time * 6F) : 0.24F; // it beats while a trial runs

        TrialModels.lamp(buffers, pose, TrialModels.CORE_LIGHTS, s, s.glow, light);
        TrialModels.glow(buffers, pose, TrialModels.CORE_HALO, s, halo * s.glow);
        if (s.open > 0.02F) TrialModels.crystal(buffers, pose, s, s.glow, light);
        if (s.open < 0.98F) {
            // The shutters rise from the base.
            pose.pushPose();
            pose.translate(0F, 3F * TrialModels.PX, 0F);
            pose.scale(1F, 1F - s.open, 1F);
            pose.translate(0F, -3F * TrialModels.PX, 0F);
            TrialModels.solid(buffers, pose, TrialModels.SHUTTER, light);
            TrialModels.lamp(buffers, pose, TrialModels.SEAL, s, s.glow, light);
            pose.popPose();
        }
        lamps(be, look, s, time, pose, buffers, light);

        DungeonHazardRenderer.render(be, partialTick, pose, buffers);
    }

    /** The wave lamps, a row in the base of each side: beaten waves lit, the one being fought blinking. */
    private static void lamps(TrialCoreBlockEntity be, CoreLook look, TrialPose.State s, float time, PoseStack pose, MultiBufferSource buffers, int light) {
        int n = Math.min(TrialPose.MAX_LAMPS, Math.max(be.run().waves(), 0));
        if (n == 0) n = 3;
        boolean narrow = n > 4; // one pixel each, so that they fit
        for (int side = 0; side < 4; side++)
            for (int i = 0; i < n; i++) {
                float k = TrialPose.lampLit(look, i, be.run().wave()) ? 1F : TrialPose.lampBlinks(look, i, be.run().wave()) && Math.sin(time * 6F) > 0 ? 0.7F : 0F;
                pose.pushPose();
                pose.translate(0.5F, 0F, 0.5F);
                pose.mulPose(Axis.YP.rotationDegrees(90F * side));
                pose.translate((n - 1 - 2 * i) * (narrow ? 1F : 1.5F) * TrialModels.PX, 0F, 0F);
                if (narrow) pose.scale(0.5F, 1F, 1F);
                pose.translate(-0.5F, 0F, -0.5F);
                TrialModels.lamp(buffers, pose, TrialModels.LAMP, s, k, light);
                pose.popPose();
            }
    }

    @Override
    public int getViewDistance() {
        return DungeonConfig.trialRenderDistance();
    }

    @Override
    public boolean shouldRenderOffScreen(TrialCoreBlockEntity be) {
        return DungeonHazardRenderer.any(be); // its traps lie all over the arena
    }

    @Override
    public AABB getRenderBoundingBox(TrialCoreBlockEntity be) {
        BlockPos p = be.getBlockPos();
        if (DungeonHazardRenderer.any(be)) return new AABB(p).inflate(DungeonConfig.arenaRadius() + 2, 12, DungeonConfig.arenaRadius() + 2);
        return new AABB(p).inflate(0.1).expandTowards(0, 0.3, 0);
    }
}
