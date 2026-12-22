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
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Draws a Trial Vault's door, prize and lights as the local player should read them (see {@link TrialPose}): shut with a
 * cyan lock until they win the trial, open on a gold crystal while it owes them, open and dark once they have taken it.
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
        Direction face = be.getBlockState().hasProperty(TrialVaultBlock.FACING) ? be.getBlockState().getValue(TrialVaultBlock.FACING) : Direction.NORTH;

        pose.pushPose();
        // The models face north, as the block model does before its blockstate turns it.
        pose.translate(0.5F, 0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(180F - face.toYRot()));
        pose.translate(-0.5F, 0F, -0.5F);

        TrialModels.lamp(buffers, pose, TrialModels.VAULT_LIGHTS, s, s.glow, light);
        TrialModels.crystal(buffers, pose, s, s.glow, light);
        if (s.open < 0.98F) {
            // The door sinks into the base.
            pose.pushPose();
            pose.translate(0F, 3.5F * TrialModels.PX, 0F);
            pose.scale(1F, 1F - s.open, 1F);
            pose.translate(0F, -3.5F * TrialModels.PX, 0F);
            TrialModels.solid(buffers, pose, TrialModels.DOOR, light);
            TrialModels.lamp(buffers, pose, TrialModels.LOCK, s, s.glow, light);
            pose.popPose();
        }
        pose.popPose();
    }

    @Override
    public int getViewDistance() {
        return DungeonConfig.trialRenderDistance();
    }

    @Override
    public AABB getRenderBoundingBox(TrialVaultBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(0.1);
    }
}
