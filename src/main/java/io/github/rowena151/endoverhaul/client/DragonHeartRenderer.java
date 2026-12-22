package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.DragonHeartBlockEntity;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.under.HeartHollows;
import io.github.rowena151.endoverhaul.under.HeartveinBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.pipeline.VertexConsumerWrapper;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The Dragon Heart in its cradle: the block's own shape ({@code scripts/dragon-heart.py}: a blocky crystal breaking out
 * of a cracked shell) drawn larger, held by strands of light from the basket's ribs, with loose shell pieces turning
 * slowly round it. On each beat it swells and flashes and the pieces are thrown out a little. Boxes and pixel textures
 * only, as vanilla would (Rowen, Dec 22). Set down anywhere else it is just its block.
 */
public final class DragonHeartRenderer implements BlockEntityRenderer<DragonHeartBlockEntity> {
    private static final ModelResourceLocation CRYSTAL = part("crystal"), SHELL = part("shell"), SHARDS = part("shards");
    private static final RenderType STRAND = RenderType.entityCutoutNoCull(EndOverhaul.id("textures/entity/dragon_heart_strand.png"));

    public DragonHeartRenderer(BlockEntityRendererProvider.Context ctx) {}

    private static ModelResourceLocation part(String name) {
        return ModelResourceLocation.standalone(EndOverhaul.id("block/dragon_heart_" + name));
    }

    /** The parts are models of their own, which no block state names. */
    static void models(ModelEvent.RegisterAdditional e) {
        e.register(CRYSTAL);
        e.register(SHELL);
        e.register(SHARDS);
    }

    @Override
    public void render(DragonHeartBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = be.getLevel();
        if (level == null) return;
        long tick = level.getGameTime();
        look(be, level, tick);
        if (!be.cradled) return;
        float now = (tick % 480_000L) + partial;
        // the beat: a quick swell that dies away, a second softer one after it
        float since = be.beatAt == Long.MIN_VALUE ? 1000 : tick - be.beatAt + partial;
        float beat = Math.min(1, swell(since) + 0.55F * swell(since - 7));
        float size = (float) UnderConfig.heartSize() * 2;
        int flash = OverlayTexture.pack(OverlayTexture.u(0.45F * beat), OverlayTexture.v(false));
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        part(SHELL, pose, buffers, size, size, OverlayTexture.NO_OVERLAY);
        part(CRYSTAL, pose, buffers, size * (1 + 0.07F * beat), size * (1 + 0.05F * beat), flash);
        pose.pushPose();
        pose.mulPose(new Quaternionf().rotationY(now * 0.01F));
        pose.translate(0, 0.03F * Mth.sin(now * 0.06F), 0);
        part(SHARDS, pose, buffers, size * (1 + 0.22F * beat), size, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        strands(buffers.getBuffer(STRAND), pose.last(), size, flash);
        pose.popPose();
    }

    /** One part, {@code wide} and {@code tall} times the block's size, standing on the cradle's plate. It lights itself, so each face has a set shade like a block's and none falls dark. */
    private static void part(ModelResourceLocation id, PoseStack pose, MultiBufferSource buffers, float wide, float tall, int overlay) {
        pose.pushPose();
        pose.scale(wide, tall, wide);
        pose.translate(-0.5, 0, -0.5);
        VertexConsumer c = new VertexConsumerWrapper(buffers.getBuffer(Sheets.cutoutBlockSheet())) {
            @Override
            public VertexConsumer setNormal(float x, float y, float z) {
                return super.setNormal(0, 1, 0);
            }
        };
        for (BakedQuad q : Minecraft.getInstance().getModelManager().getModel(id).getQuads(null, null, RandomSource.create(0), ModelData.EMPTY, null)) {
            float shade = switch (q.getDirection()) {
                case UP -> 1;
                case NORTH, SOUTH -> 0.92F;
                case EAST, WEST -> 0.8F;
                case DOWN -> 0.7F;
            };
            c.putBulkData(pose.last(), q, shade, shade, shade, 1, LightTexture.FULL_BRIGHT, overlay);
        }
        pose.popPose();
    }

    private static float swell(float t) {
        return t < 0 ? 0 : t < 3 ? t / 3 : (float) Math.exp(-(t - 3) / 6);
    }

    /** Whether the Heart is cradled (looked at twice a second), and when its plate last lit for a beat. */
    private static void look(DragonHeartBlockEntity be, Level level, long tick) {
        if (tick == be.lookedAt) return;
        BlockPos pos = be.getBlockPos();
        if (be.lookedAt == Long.MIN_VALUE || tick % 10 == 0 || tick < be.lookedAt) be.cradled = HeartHollows.cradled(level, pos);
        be.lookedAt = tick;
        var under = level.getBlockState(pos.below());
        boolean beating = be.cradled && under.is(ModUnder.HEARTVEIN.get()) && under.getValue(HeartveinBlock.BEAT);
        if (beating && !be.beating) be.beatAt = tick;
        be.beating = beating;
    }

    /** Strands from the basket's ribs into the crystal: each a flat vein, crossed with another like a vanilla plant. */
    private static void strands(VertexConsumer c, PoseStack.Pose p, float size, int overlay) {
        for (int k = 0; k < 4; k++) {
            int sx = (k & 1) == 0 ? -1 : 1, sz = (k & 2) == 0 ? -1 : 1;
            Vector3f from = new Vector3f(sx * 1.5F, 2.75F, sz * 1.5F), to = new Vector3f(sx * 0.12F * size, 0.6F * size, sz * 0.12F * size);
            Vector3f along = new Vector3f(to).sub(from);
            float len = along.length();
            Vector3f flat = new Vector3f(along).cross(0, 1, 0).normalize(0.5F), up = new Vector3f(flat).cross(along).normalize(0.5F);
            for (Vector3f w : new Vector3f[] {flat, up}) {
                corner(c, p, from, w, -1, 0, 1, overlay);
                corner(c, p, to, w, -1, len, 1, overlay);
                corner(c, p, to, w, 1, len, 0, overlay);
                corner(c, p, from, w, 1, 0, 0, overlay);
            }
        }
    }

    private static void corner(VertexConsumer c, PoseStack.Pose p, Vector3f at, Vector3f w, int side, float u, float v, int overlay) {
        c.addVertex(p, at.x + w.x * side, at.y + w.y * side, at.z + w.z * side).setColor(-1).setUv(u, v).setOverlay(overlay).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0, 1, 0);
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    @Override
    public AABB getRenderBoundingBox(DragonHeartBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(5);
    }
}
