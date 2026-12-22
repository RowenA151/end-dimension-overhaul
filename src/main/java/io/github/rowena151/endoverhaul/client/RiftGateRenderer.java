package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.block.RiftGateBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * The Rift Gate's star window: the vanilla End-portal star field ({@link StarWindow}) in the middle of each face, over
 * the model's black window (pixels 5..11 of 16). Faces against a solid block are skipped.
 */
public class RiftGateRenderer implements BlockEntityRenderer<RiftGateBlockEntity> {
    /** Stars sit just outside each face: over the model's window (0 px) and under a chained half's chain cross (0.25 px out). */
    private static final float A = 5 / 16F, B = 11 / 16F, OUT = 0.002F;

    public RiftGateRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(RiftGateBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        StarWindow c = StarWindow.of(buffers, pose.last().pose());
        Level level = be.getLevel();
        BlockPos pos = be.getBlockPos();
        float lo = -OUT, hi = 1 + OUT;
        for (Direction d : Direction.values()) {
            if (level != null) {
                BlockPos n = pos.relative(d);
                if (level.getBlockState(n).isSolidRender(level, n)) continue;
            }
            switch (d) {
                case SOUTH -> quad(c, d, A, A, hi, B, A, hi, B, B, hi, A, B, hi);
                case NORTH -> quad(c, d, A, B, lo, B, B, lo, B, A, lo, A, A, lo);
                case EAST -> quad(c, d, hi, B, A, hi, B, B, hi, A, B, hi, A, A);
                case WEST -> quad(c, d, lo, A, A, lo, A, B, lo, B, B, lo, B, A);
                case DOWN -> quad(c, d, A, lo, A, B, lo, A, B, lo, B, A, lo, B);
                case UP -> quad(c, d, A, hi, B, B, hi, B, B, hi, A, A, hi, A);
            }
        }
    }

    private static void quad(StarWindow c, Direction d, float x0, float y0, float z0, float x1, float y1, float z1,
            float x2, float y2, float z2, float x3, float y3, float z3) {
        c.corner(x0, y0, z0, d.getStepX(), d.getStepY(), d.getStepZ());
        c.corner(x1, y1, z1, d.getStepX(), d.getStepY(), d.getStepZ());
        c.corner(x2, y2, z2, d.getStepX(), d.getStepY(), d.getStepZ());
        c.corner(x3, y3, z3, d.getStepX(), d.getStepY(), d.getStepZ());
    }
}
