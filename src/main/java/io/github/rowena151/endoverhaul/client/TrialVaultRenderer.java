package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.anim.TrialPose;
import io.github.rowena151.endoverhaul.anim.TrialPose.VaultLook;
import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.dungeon.TrialVaultBlock;
import io.github.rowena151.endoverhaul.dungeon.TrialVaultBlockEntity;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Draws a Trial Vault's door, prize and lights as the local player should read them (see {@link TrialPose}): shut with a
 * cyan lock until they win the trial, open and gold while it owes them, open and dark once they have taken it.
 * From near by, what it may hold turns in the crystal's place, one thing after another.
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
        float shown = 0F;
        List<Item> prizes = be.prizes(viewer);
        if (!prizes.isEmpty() && s.prize > 0.02F) {
            float far = DungeonConfig.prizeDistance() - (float) Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(be.getBlockPos().getCenter());
            int each = DungeonConfig.prizeTicks();
            float at = (now % (each * (long) prizes.size()) + partialTick) / each;
            shown = Mth.clamp(far, 0F, 1F);
            if (shown > 0F) {
                float in = at - (int) at;
                ItemStack prize = new ItemStack(prizes.get(Math.min((int) at, prizes.size() - 1)));
                TrialModels.prize(buffers, pose, s, prize, shown * Mth.clamp(Math.min(in, 1F - in) * 6F, 0F, 1F), light, level);
            }
        }
        TrialModels.crystal(buffers, pose, s, s.glow, light, 1F - shown);
        TrialModels.glow(buffers, pose, TrialModels.VAULT_HALO, s, 0.2F * s.glow);
        leaf(buffers, pose, s, light, 3F, 1F, TrialModels.DOOR_RIGHT, TrialModels.LOCK_RIGHT);
        leaf(buffers, pose, s, light, 13F, -1F, TrialModels.DOOR_LEFT, TrialModels.LOCK_LEFT);
        pose.popPose();
    }

    /** One leaf of the door, swung out about its hinge at {@code x} in the front post. */
    private static void leaf(MultiBufferSource buffers, PoseStack pose, TrialPose.State s, int light, float x, float way, ModelResourceLocation door, ModelResourceLocation lock) {
        pose.pushPose();
        pose.translate(x * TrialModels.PX, 0F, TrialModels.PX);
        pose.mulPose(Axis.YP.rotationDegrees(way * 105F * s.open));
        pose.translate(-x * TrialModels.PX, 0F, -TrialModels.PX);
        TrialModels.solid(buffers, pose, door, light);
        TrialModels.lamp(buffers, pose, lock, s, s.glow, light);
        pose.popPose();
    }

    @Override
    public int getViewDistance() {
        return DungeonConfig.trialRenderDistance();
    }

    @Override
    public AABB getRenderBoundingBox(TrialVaultBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(0.5);
    }
}
