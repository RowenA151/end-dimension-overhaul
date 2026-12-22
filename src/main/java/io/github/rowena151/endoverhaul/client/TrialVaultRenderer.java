package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.anim.TrialPose;
import io.github.rowena151.endoverhaul.anim.TrialPose.VaultLook;
import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.dungeon.TrialVaultBlock;
import io.github.rowena151.endoverhaul.dungeon.TrialVaultBlockEntity;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Draws a Trial Vault's doors, lamp and lights as the local player should read them (see {@link TrialPose}): shut with a
 * dim cyan lock until they win the trial, standing open on a gold-lit heap while it owes them, and ajar on a dark empty
 * box once they have taken it.
 */
public class TrialVaultRenderer implements BlockEntityRenderer<TrialVaultBlockEntity> {
    public TrialVaultRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(TrialVaultBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = be.getLevel();
        if (level == null) return;
        long now = level.getGameTime();
        float time = ((now % 480_000L) + partialTick) / 20F;
        UUID viewer = Minecraft.getInstance().player == null ? null : Minecraft.getInstance().player.getUUID();
        VaultLook look = be.look(viewer, now);
        TrialPose.State s = be.drawn;
        s.vault(look, time);
        float beat = 0.88F + 0.12F * (float) Math.sin(time * (look == VaultLook.OWED ? 3.5F : 1.6F));
        Direction face = be.getBlockState().hasProperty(TrialVaultBlock.FACING) ? be.getBlockState().getValue(TrialVaultBlock.FACING) : Direction.NORTH;

        pose.pushPose();
        // The models face north, as the block model does before its blockstate turns it.
        pose.translate(0.5F, 0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(180F - face.toYRot()));
        pose.translate(-0.5F, 0F, -0.5F);

        TrialModels.glow(buffers, pose, TrialModels.VAULT_GLOW, s, 0.8F * s.glow * beat);
        door(buffers, pose, s, beat, light, true);
        door(buffers, pose, s, beat, light, false);
        if (s.shaft > 0.01F) {
            TrialModels.glow(buffers, pose, TrialModels.VAULT_INSIDE, s, 0.42F * s.shaft * beat);
            TrialModels.crystal(buffers, pose, TrialModels.LOOT, s, 1F, light);
            TrialModels.glow(buffers, pose, TrialModels.LOOT, s, 0.35F * s.shaft * beat);
            // Light spilling out over the floor and up the doorway.
            float out = -16F * (float) DungeonConfig.trialSpillLength(), k = 0.34F * s.shaft * beat;
            if (out < 0F) {
                TrialModels.sheet(buffers, pose, new float[] {3, 2.2F, 1}, new float[] {13, 2.2F, 1}, new float[] {17, 0.3F, out}, new float[] {-1, 0.3F, out}, s, k);
                for (float x : new float[] {3F, 6.3F, 9.7F, 13F})
                    TrialModels.sheet(buffers, pose, new float[] {x, 2.2F, 1}, new float[] {x, 11F, 1}, new float[] {8 + (x - 8) * 1.8F, 13F, out * 0.8F},
                            new float[] {8 + (x - 8) * 1.8F, 0.3F, out * 0.8F}, s, k * 0.5F);
            }
        }
        TrialModels.crystalCage(buffers, pose, s, 8F, s.lift, 8F, 0.55F, beat, light);
        pose.popPose();
    }

    /** One leaf, swung out about its hinge in the front post. */
    private static void door(MultiBufferSource buffers, PoseStack pose, TrialPose.State s, float beat, int light, boolean left) {
        pose.pushPose();
        pose.translate((left ? 3F : 13F) * TrialModels.PX, 0F, 1.2F * TrialModels.PX);
        pose.mulPose(Axis.YP.rotationDegrees((left ? 1F : -1F) * 112F * s.open));
        if (!left) pose.translate(-5F * TrialModels.PX, 0F, 0F);
        TrialModels.solid(buffers, pose, left ? TrialModels.DOOR_LEFT : TrialModels.DOOR_RIGHT, light);
        TrialModels.glow(buffers, pose, left ? TrialModels.LOCK_LEFT : TrialModels.LOCK_RIGHT, s, 0.9F * s.glow * beat);
        pose.popPose();
    }

    @Override
    public int getViewDistance() {
        return DungeonConfig.trialRenderDistance();
    }

    @Override
    public AABB getRenderBoundingBox(TrialVaultBlockEntity be) {
        BlockPos p = be.getBlockPos();
        return new AABB(p).inflate(Math.max(1.0, DungeonConfig.trialSpillLength()), 1.0, Math.max(1.0, DungeonConfig.trialSpillLength()));
    }
}
