package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.dungeon.DungeonHazards;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Draws the two arena traps that are things, for {@link TrialCoreRenderer}: a blink trap is a ragged hole worn through the
 * floor, pixel by pixel, with the void showing in it and its broken edge lit violet (it gapes as it winds up, and is
 * all but shut while spent); a fall is a loose block of the arena, shaking overhead until it comes down. The rest of the
 * traps are ground, wind and breath alone ({@link DungeonHazards}, {@code fx.Stir}): nothing is drawn on the floor to
 * mark where a hit lands (docs/THEME.md).
 */
final class DungeonHazardRenderer {
    private static final int VIOLET = 0xA45CFF, PALE = 0xD9B8FF;
    /** Ticks a loose block takes to come down once it lets go, and how high it hangs until then. */
    private static final float FALL_TICKS = 14, HANGS = drop(FALL_TICKS);
    /** Pixels of the hole's edge to a block, and the floor heights its void and its edge lie at. */
    private static final int PIXELS = 8;
    private static final float VOID_Y = 0.012F, EDGE_Y = 0.02F;

    private DungeonHazardRenderer() {}

    /** Whether {@code core}'s arena has anything of this to draw. */
    static boolean any(TrialCoreBlockEntity core) {
        return !core.hazards().strikes().isEmpty() || !core.hazards().traps().isEmpty();
    }

    static void render(TrialCoreBlockEntity core, float partial, PoseStack pose, MultiBufferSource buffers) {
        DungeonHazards h = core.hazards();
        if (core.getLevel() == null || !any(core)) return;
        long tick = core.getLevel().getGameTime();
        Vec3 o = Vec3.atLowerCornerOf(core.getBlockPos());
        Matrix4f m = pose.last().pose();
        if (!h.traps().isEmpty()) {
            VertexConsumer dark = buffers.getBuffer(RenderType.endPortal());
            for (DungeonHazards.Trap t : h.traps()) hole(dark, m, t, o, tick, partial, true);
            VertexConsumer lit = buffers.getBuffer(RenderType.debugQuads());
            for (DungeonHazards.Trap t : h.traps()) hole(lit, m, t, o, tick, partial, false);
        }
        for (DungeonHazards.Strike s : h.strikes()) if (s.kind() == DungeonHazards.Kind.FALL) loose(core, s, h.fall(), o, tick, partial, pose, buffers);
    }

    /** One blink trap's hole: its void ({@code inside}), or the lit pixels of its broken edge. */
    private static void hole(VertexConsumer c, Matrix4f m, DungeonHazards.Trap t, Vec3 o, long tick, float partial, boolean inside) {
        float r = (float) DungeonConfig.blinkTrapRadius(), spent = t.armedAt() - tick - partial, wind = 0;
        if (spent > 0) r *= 0.2F + 0.6F * Mth.square(Mth.clamp(1 - spent / Math.max(1, DungeonConfig.blinkRearmTicks()), 0, 1));
        else if (t.blinkAt() >= 0) wind = Mth.clamp(1 - (t.blinkAt() - tick - partial) / Math.max(1, DungeonConfig.blinkWindupTicks()), 0, 1);
        r *= 1 + 0.25F * wind;
        float x0 = (float) (t.at.getX() + 0.5 - o.x), y = (float) (t.at.getY() - o.y), z0 = (float) (t.at.getZ() + 0.5 - o.z), px = 1F / PIXELS;
        int reach = Mth.ceil(r * 1.3F * PIXELS);
        for (int i = -reach; i < reach; i++)
            for (int j = -reach; j < reach; j++) {
                float d = Mth.sqrt((i + 0.5F) * (i + 0.5F) + (j + 0.5F) * (j + 0.5F)) * px + ragged(t, i, j);
                if (d > r) continue;
                boolean edge = d > r - px * (1.2F + wind);
                if (edge == inside) continue;
                float x = x0 + i * px, z = z0 + j * px;
                if (inside) {
                    c.addVertex(m, x, y + VOID_Y, z);
                    c.addVertex(m, x, y + VOID_Y, z + px);
                    c.addVertex(m, x + px, y + VOID_Y, z + px);
                    c.addVertex(m, x + px, y + VOID_Y, z);
                    continue;
                }
                float flicker = 0.55F + 0.35F * Mth.sin((tick % 100_000 + partial) * (0.12F + 0.5F * wind) + i * 1.7F + j * 2.3F);
                int rgb = wind > 0.5F ? PALE : VIOLET, a = (int) (255 * Mth.clamp((spent > 0 ? 0.5F : 1) * (flicker + 0.4F * wind), 0.1F, 1));
                lit(c, m, x, y + EDGE_Y, z, rgb, a);
                lit(c, m, x, y + EDGE_Y, z + px, rgb, a);
                lit(c, m, x + px, y + EDGE_Y, z + px, rgb, a);
                lit(c, m, x + px, y + EDGE_Y, z, rgb, a);
            }
    }

    /** How far the hole's edge is broken in or out at a pixel, blocks: in bites two pixels wide, each hole its own. */
    private static float ragged(DungeonHazards.Trap t, int i, int j) {
        long k = net.minecraft.util.Mth.getSeed(t.at.getX() * 31 + Math.floorDiv(i, 2), t.at.getY(), t.at.getZ() * 31 + Math.floorDiv(j, 2));
        return ((k >> 16 & 255) / 255F - 0.4F) * 0.4F;
    }

    private static void lit(VertexConsumer c, Matrix4f m, float x, float y, float z, int rgb, int a) {
        c.addVertex(m, x, y, z).setColor(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, a);
    }

    /** How far a loose block still has to fall with {@code left} ticks to go. */
    private static float drop(float left) {
        return 0.04F * left * left + 0.1F * left;
    }

    /** The loose block: shaking harder and harder where it hangs, then on its way down. */
    private static void loose(TrialCoreBlockEntity core, DungeonHazards.Strike s, String block, Vec3 o, long tick, float partial, PoseStack pose, MultiBufferSource buffers) {
        float left = s.lands() - tick - partial;
        if (left < -1) return;
        float falling = Math.min(left, FALL_TICKS), up = left > FALL_TICKS ? HANGS : drop(falling), shake = 0, grown = 1;
        if (left > FALL_TICKS) {
            float age = tick + partial - s.marked();
            shake = 0.05F + 0.1F * Mth.clamp(age / Math.max(1, s.lands() - s.marked() - FALL_TICKS), 0, 1);
            grown = Mth.clamp(age / 5F, 0.05F, 1); // it works loose, it does not pop into the air
        }
        var state = DungeonHazards.fallState(block);
        int light = net.minecraft.client.renderer.LevelRenderer.getLightColor(core.getLevel(), net.minecraft.core.BlockPos.containing(s.at().x, s.at().y + up, s.at().z));
        float big = (float) DungeonConfig.fallRadius() * 1.3F * grown, t = tick % 100_000 + partial;
        pose.pushPose();
        pose.translate(s.at().x - o.x + Mth.sin(t * 2.3F) * shake, s.at().y - o.y + up + big / 2, s.at().z - o.z + Mth.cos(t * 2.9F) * shake);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees((float) (s.at().x * 37 % 360)));
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees((FALL_TICKS - falling) * 6 + Mth.sin(t * 1.9F) * shake * 40));
        pose.scale(big, big, big);
        pose.translate(-0.5, -0.5, -0.5);
        net.minecraft.client.Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, pose, buffers, light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
