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
 * behind a gold seal when they have won it, shuttered and dark after a failed run. On its top stands a crystal
 * for each wave, broken as that wave is beaten, and while a trial runs its cage is full of light that drains with the time.
 * Its arena's traps are drawn with it ({@link DungeonHazardRenderer}).
 */
public class TrialCoreRenderer implements BlockEntityRenderer<TrialCoreBlockEntity> {
    /** Pixel rows between the cage's two slabs. */
    private static final int ROWS = 10;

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
        long left = be.run().timeLeft(now);
        s.core(look, fighting && be.run().keyed(), be.run().wave(), TrialPose.charge(look, left, be.runTicks()), time);

        // While a trial runs the corner lamps step back, so that the wave crystals between them stand out.
        TrialModels.lamp(buffers, pose, TrialModels.CORE_LIGHTS, s, s.glow * (fighting ? 0.35F : 1F), light);
        if (!fighting) TrialModels.glow(buffers, pose, TrialModels.CORE_HALO, s, 0.24F * s.glow);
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
        crystals(be, look, s, time, pose, buffers, light);
        charge(be, s, left, time, pose, buffers);

        DungeonHazardRenderer.render(be, partialTick, pose, buffers);
    }

    /** The wave crystals on the top: one a wave, broken to its stub when that wave is beaten, the one being fought beating. */
    private static void crystals(TrialCoreBlockEntity be, CoreLook look, TrialPose.State s, float time, PoseStack pose, MultiBufferSource buffers, int light) {
        int n = TrialPose.crystals(be.run().waves());
        for (int i = 0; i < n; i++) {
            float[] at = TrialPose.crystalSpot(i, n);
            float up = s.grown[i], k = s.glow;
            boolean beats = TrialPose.crystalBeats(look, i, be.run().wave());
            if (look == CoreLook.FIGHTING && !beats) k *= 0.6F; // still to come
            float halo = beats ? 0.4F + 0.2F * (float) Math.sin(time * 6F) : 0.15F;
            pose.pushPose();
            pose.translate(0.5F + at[0], 1F, 0.5F + at[1]);
            pose.mulPose(Axis.YP.rotation((float) Math.atan2(at[0], at[1])));
            pose.mulPose(Axis.XP.rotationDegrees(8F)); // leaning out
            pose.mulPose(Axis.YP.rotationDegrees(20F + 35F * i));
            if (n > 3) pose.scale(0.75F, 1F, 0.75F);
            pose.pushPose();
            pose.translate(-0.5F, -1F, -0.5F);
            TrialModels.lamp(buffers, pose, TrialModels.WAVE_STUB, s, 0F, light);
            pose.popPose();
            if (up > 0.02F) {
                pose.scale(1F, up * at[2] * 2F, 1F);
                pose.translate(-0.5F, -1F, -0.5F);
                TrialModels.lamp(buffers, pose, TrialModels.WAVE_CRYSTAL, s, k, light);
                pose.translate(0.5F, 1F, 0.5F);
                pose.scale(1.5F, 1.08F, 1.5F);
                pose.translate(-0.5F, -1F, -0.5F);
                TrialModels.glow(buffers, pose, TrialModels.WAVE_CRYSTAL, s, halo * k * up);
            }
            pose.popPose();
        }
    }

    /** The time left: light standing in the cage a pixel row at a time, draining from the top; near the end it flickers. */
    private static void charge(TrialCoreBlockEntity be, TrialPose.State s, long left, float time, PoseStack pose, MultiBufferSource buffers) {
        float rows = s.charge * ROWS;
        if (rows <= 0.02F) return;
        float beat = left < DungeonConfig.lastSeconds() * 20L && Math.sin(time * 12F) < 0 ? 0.35F : 1F;
        for (int y = 0; y < rows; y++) {
            float full = Math.min(1F, rows - y);
            boolean top = y + 1 >= rows;
            float flow = 0.42F + 0.08F * (float) Math.sin(y * 1.9F - time * 5F); // it runs down through the rows
            pose.pushPose();
            pose.translate(0F, y * TrialModels.PX, 0F);
            pose.translate(0F, 3F * TrialModels.PX, 0F);
            pose.scale(1F, full, 1F);
            pose.translate(0F, -3F * TrialModels.PX, 0F);
            TrialModels.glow(buffers, pose, TrialModels.CHARGE, s, (top ? 0.9F : flow) * beat * s.open);
            pose.popPose();
        }
    }

    @Override
    public int getViewDistance() {
        return DungeonConfig.trialRenderDistance();
    }

    @Override
    public boolean shouldRenderOffScreen(TrialCoreBlockEntity be) {
        // Its traps lie all over the arena. Always true: the game asks only when it builds the core's piece of land, mostly
        // before any trial runs; asked for the traps of the moment, a hole vanished whenever the core was out of view.
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(TrialCoreBlockEntity be) {
        BlockPos p = be.getBlockPos();
        if (DungeonHazardRenderer.any(be)) return new AABB(p).inflate(DungeonConfig.arenaRadius() + 2, 12, DungeonConfig.arenaRadius() + 2);
        return new AABB(p).inflate(0.1).expandTowards(0, 0.5, 0);
    }
}
