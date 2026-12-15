package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.lith.Lith;
import io.github.rowena151.endoverhaul.lith.LithVariant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Draws a Lith out of real End blocks: a pitted slab of end stone 5 across with a jagged underside, and on its back
 * and belly whatever its variant carries (chorus, crystal, a crying pool, trailing tendrils, First carvings, a broken
 * purpur wall, craters). The violet seams are crying obsidian along its edges. Each variant's block layout is built
 * once; a Lith's lane id picks which edge blocks are worn away, so two Liths of a kind still differ.
 */
public class LithRenderer extends EntityRenderer<Lith> {
    private record Part(int x, int y, int z, BlockState state) {}

    private final BlockRenderDispatcher blocks;
    private final Map<LithVariant, List<Part>> layouts = new EnumMap<>(LithVariant.class);

    public LithRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        blocks = ctx.getBlockRenderDispatcher();
        shadowRadius = 2.0F;
    }

    private List<Part> layout(LithVariant v) {
        return layouts.computeIfAbsent(v, LithRenderer::build);
    }

    /** Local block cells: x and z from -2 to 2 across the body, y 1 its back, 0 its body, -1 and -2 the underside. */
    private static List<Part> build(LithVariant v) {
        List<Part> out = new ArrayList<>();
        BlockState stone = Blocks.END_STONE.defaultBlockState(), seam = Blocks.CRYING_OBSIDIAN.defaultBlockState();
        Random r = new Random(v.ordinal() * 31L + 7);
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++) {
                boolean corner = Math.abs(x) == 2 && Math.abs(z) == 2;
                if (corner) continue;
                boolean edge = Math.abs(x) == 2 || Math.abs(z) == 2;
                BlockState back = stone;
                if (v == LithVariant.POCKED && !edge && r.nextInt(3) == 0) back = null; // craters
                if (v == LithVariant.POOLED && Math.abs(x) <= 1 && Math.abs(z) <= 1) back = Blocks.CRYING_OBSIDIAN.defaultBlockState();
                if (v == LithVariant.CARVED && edge && r.nextInt(2) == 0) back = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
                if (back != null) out.add(new Part(x, 1, z, back));
                BlockState body = edge && r.nextInt(5) == 0 ? seam : stone;
                if (v == LithVariant.CARVED && edge) body = Blocks.END_STONE_BRICKS.defaultBlockState();
                if (v == LithVariant.POCKED && edge && r.nextInt(3) == 0) body = Blocks.OBSIDIAN.defaultBlockState();
                out.add(new Part(x, 0, z, body));
                if (Math.abs(x) <= 1 && Math.abs(z) <= 1) out.add(new Part(x, -1, z, stone));
                else if (r.nextInt(3) == 0) out.add(new Part(x, -1, z, stone)); // jagged underside
            }
        out.add(new Part(0, -2, 0, stone));
        if (r.nextBoolean()) out.add(new Part(r.nextInt(3) - 1, -2, r.nextInt(3) - 1, stone));
        switch (v) {
            case GROVE -> {
                out.add(new Part(1, 2, -1, Blocks.CHORUS_PLANT.defaultBlockState()));
                out.add(new Part(1, 3, -1, Blocks.CHORUS_FLOWER.defaultBlockState().setValue(ChorusFlowerBlock.AGE, 5)));
                out.add(new Part(-1, 2, 1, Blocks.CHORUS_FLOWER.defaultBlockState().setValue(ChorusFlowerBlock.AGE, 3)));
            }
            case SHELF -> {
                BlockState c = Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP);
                out.add(new Part(1, 2, 1, c));
                out.add(new Part(-1, 2, -1, c));
                out.add(new Part(0, 2, 1, Blocks.LARGE_AMETHYST_BUD.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP)));
                out.add(new Part(-2, 2, 0, Blocks.MEDIUM_AMETHYST_BUD.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP)));
            }
            case KELP -> {
                BlockState t = io.github.rowena151.endoverhaul.registry.ModWorldgen.VOID_TENDRIL.get().defaultBlockState();
                for (int[] c : new int[][] {{1, 1}, {-1, 0}, {0, -1}, {2, 0}})
                    for (int y = -2; y >= -2 - 3 - Math.abs(c[0] + c[1]); y--) out.add(new Part(c[0], y, c[1], t));
            }
            case RUIN -> {
                out.add(new Part(-1, 2, 0, Blocks.PURPUR_PILLAR.defaultBlockState()));
                out.add(new Part(-1, 3, 0, Blocks.PURPUR_PILLAR.defaultBlockState()));
                out.add(new Part(0, 2, 0, Blocks.PURPUR_BLOCK.defaultBlockState()));
                out.add(new Part(-1, 2, 1, Blocks.PURPUR_STAIRS.defaultBlockState()));
            }
            default -> {
            }
        }
        return out;
    }

    @Override
    public void render(Lith lith, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        float g = lith.growth();
        pose.mulPose(Axis.YP.rotationDegrees(-lith.getViewYRot(partialTick)));
        pose.scale(g, g, g);
        // The entity's feet are at its box's bottom (2 tall): block layer y 0 is its body, its back flush with the top.
        int wear = lith.laneId() * 7919;
        // A slow breathing heave on the seams: the whole slab rises and sinks a little.
        float heave = (float) Math.sin((lith.tickCount + partialTick) / 30.0) * 0.04F;
        for (Part p : layout(lith.variant())) {
            boolean edgeCell = Math.abs(p.x()) == 2 || Math.abs(p.z()) == 2;
            if (edgeCell && p.y() == 1 && Math.floorMod(wear + p.x() * 13 + p.z() * 5, 7) == 0) continue; // worn away
            pose.pushPose();
            pose.translate(p.x() - 0.5, p.y() + heave, p.z() - 0.5);
            blocks.renderSingleBlock(p.state(), pose, buffers, light, lith.hurtTime > 0 ? OverlayTexture.pack(0, true) : OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        pose.popPose();
        super.render(lith, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(Lith lith) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
