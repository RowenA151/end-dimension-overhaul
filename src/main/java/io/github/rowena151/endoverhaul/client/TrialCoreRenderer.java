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
 * Draws a Trial Core's claws, crystal and lights as the local player should read them (see {@link TrialPose}): open and
 * cyan with a soft column of light when they can start it, blazing with its clock ringed round it while a trial runs,
 * shut over a gold crystal when they have won it (the ring fills back up as their wait runs out), dark after a failed run.
 * The lamps along the pedestal are its waves. Its arena's traps are drawn with it ({@link DungeonHazardRenderer}).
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
        s.core(look, time);
        boolean fighting = look == CoreLook.FIGHTING;
        float beat = 0.86F + 0.14F * (float) Math.sin(time * (fighting ? 7F : 2F));

        TrialModels.glow(buffers, pose, TrialModels.CORE_GLOW, s, 0.8F * s.glow * beat);

        // The four claws, one to a corner: shut they lean in over the crystal, open they spread like petals.
        float lean = 14F - 42F * s.open;
        for (int i = 0; i < 4; i++) {
            pose.pushPose();
            pose.translate(0.5F, 11F * TrialModels.PX, 0.5F);
            pose.mulPose(Axis.YP.rotationDegrees(45F + 90F * i));
            pose.translate(0F, 0F, -6.3F * TrialModels.PX);
            pose.mulPose(Axis.XP.rotationDegrees(lean));
            pose.translate(-0.5F, 0F, -8F * TrialModels.PX);
            TrialModels.solid(buffers, pose, TrialModels.CLAW, light);
            TrialModels.glow(buffers, pose, TrialModels.CLAW_GLOW, s, 0.75F * s.glow * beat);
            pose.popPose();
        }

        float bob = (float) Math.sin(time * 1.6F) * 0.5F * s.open;
        TrialModels.crystalCage(buffers, pose, s, 8F, s.lift + bob, 8F, fighting ? 1.08F : 1F, beat, light);
        ring(be, look, s, viewer, now, time, pose, buffers);
        lamps(be, look, s, time, pose, buffers, light);

        DungeonHazardRenderer.render(be, partialTick, pose, buffers);

        // The column of light over the open claws: soft-edged blades crossed on the crystal, a slim bright set inside.
        float top = 16F * (float) DungeonConfig.trialShaftHeight() * (0.4F + 0.6F * s.shaft);
        if (s.shaft > 0.01F && top > 12F)
            for (int i = 0; i < 4; i++) {
                float a = (float) Math.PI / 4F * i + time * 0.15F;
                TrialModels.blade(buffers, pose, a, 8F, 11.5F, 11.5F + top, s, 0.36F * s.shaft * beat);
                TrialModels.blade(buffers, pose, a, 2.5F, 11.5F, 11.5F + top * 0.8F, s, 0.55F * s.shaft * beat);
            }
    }

    /** Twelve motes round the crystal: the trial's clock running down, or the winner's wait filling back up. Lilac in a keyed trial. */
    private static void ring(TrialCoreBlockEntity be, CoreLook look, TrialPose.State s, UUID viewer, long now, float time, PoseStack pose, MultiBufferSource buffers) {
        int lit;
        if (look == CoreLook.FIGHTING) lit = TrialPose.motes(be.run().timeLeft(now), DungeonConfig.runTicks());
        else if (look == CoreLook.DONE && viewer != null && be.run().onCooldown(viewer, now))
            lit = TrialPose.MOTES - TrialPose.motes(be.run().cooldownLeft(viewer, now), DungeonConfig.cooldownTicks());
        else return;
        boolean keyed = look == CoreLook.FIGHTING && be.run().keyed();
        float r = keyed ? (TrialPose.LILAC >> 16 & 255) / 255F : s.r, g = keyed ? (TrialPose.LILAC >> 8 & 255) / 255F : s.g, b = keyed ? (TrialPose.LILAC & 255) / 255F : s.b;
        float turn = look == CoreLook.FIGHTING ? time * 0.6F : 0F, radius = look == CoreLook.FIGHTING ? 12F : 9.5F, y = look == CoreLook.FIGHTING ? s.lift : 14.2F;
        for (int i = 0; i < TrialPose.MOTES; i++) {
            double a = Math.PI * 2 * i / TrialPose.MOTES;
            pose.pushPose();
            pose.translate(0.5F, y * TrialModels.PX, 0.5F);
            pose.mulPose(Axis.YP.rotation(turn - (float) a));
            pose.translate(0F, 0F, -radius * TrialModels.PX);
            pose.translate(-0.5F, -0.5F, -0.5F);
            TrialModels.glow(buffers, pose, TrialModels.MOTE, r, g, b, i < lit ? 1F : 0.16F);
            pose.popPose();
        }
    }

    /** The wave lamps, a row on each side of the pedestal's step. */
    private static void lamps(TrialCoreBlockEntity be, CoreLook look, TrialPose.State s, float time, PoseStack pose, MultiBufferSource buffers, int light) {
        int n = Math.min(TrialPose.MAX_LAMPS, Math.max(be.run().waves(), 0));
        if (n == 0) n = 3;
        float gap = Math.min(3F, 9F / n);
        for (int side = 0; side < 4; side++)
            for (int i = 0; i < n; i++) {
                pose.pushPose();
                pose.translate(0.5F, 4.5F * TrialModels.PX, 0.5F);
                pose.mulPose(Axis.YP.rotationDegrees(90F * side));
                pose.translate((n - 1 - 2 * i) * gap / 2F * TrialModels.PX, 0F, -6F * TrialModels.PX);
                pose.translate(-0.5F, -0.5F, -0.5F);
                TrialModels.solid(buffers, pose, TrialModels.LAMP_SOCKET, light);
                float k = TrialPose.lampLit(look, i, be.run().wave()) ? 1F
                        : TrialPose.lampBlinks(look, i, be.run().wave()) ? 0.45F + 0.4F * (float) Math.sin(time * 6F) : 0.12F * s.glow;
                TrialModels.glow(buffers, pose, TrialModels.LAMP, s, k);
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
        if (DungeonHazardRenderer.any(be)) return new AABB(p).inflate(DungeonConfig.arenaRadius() + 2, 6 + DungeonConfig.trialShaftHeight(), DungeonConfig.arenaRadius() + 2);
        return new AABB(p.getX() - 0.5, p.getY(), p.getZ() - 0.5, p.getX() + 1.5, p.getY() + 2 + DungeonConfig.trialShaftHeight(), p.getZ() + 1.5);
    }
}
