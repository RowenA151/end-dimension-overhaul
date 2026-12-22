package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.registry.ModDomain;
import io.github.rowena151.endoverhaul.under.HeartVessels;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * A cradled Dragon Heart's beat, seen running out through the wood: on each thump a ring of light leaves the cradle and
 * travels along the living Heartvein ({@link HeartVessels}), up the trunk, out along limbs and roots. The server tells
 * the client of the beat (a block event on the Heart), so the light and the sound start together. The ring is the wood's
 * own faces lit full bright, a hard front with a tail fading behind it, and a few sparks thrown off the front.
 */
public final class HeartPulse {
    private HeartPulse() {}

    /** One Heart's vessels as last read, and the age of the beat running through them (-1: at rest). */
    private static final class Pulse {
        List<long[]> steps = List.of();
        /** For each vein of {@code steps}, a bit for each side (by 3D data value) that is open. */
        List<byte[]> faces = List.of();
        long readAt = Long.MIN_VALUE;
        double front = -1;
    }

    private static final Map<BlockPos, Pulse> PULSES = new HashMap<>();
    private static ClientLevel of;
    /** Most veins one Heart lights, and the ticks between two readings of them: bounds on the work, not on the look. */
    private static final int MOST_VEINS = 6000, READ_EVERY = 200;

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent e) -> {
            if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) draw(e);
        });
    }

    /** A Heart has just beaten at {@code heart}. */
    public static void beat(BlockPos heart) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || UnderConfig.beatWaveGlow() <= 0 && UnderConfig.beatWaveMotes() <= 0) return;
        if (of != level) PULSES.clear();
        of = level;
        Pulse p = PULSES.computeIfAbsent(heart.immutable(), h -> new Pulse());
        long now = level.getGameTime();
        // the wood changes seldom (a vein cut or woken): read it again every ten seconds or so, not on every beat
        if (p.readAt == Long.MIN_VALUE || now - p.readAt >= READ_EVERY || now < p.readAt) {
            p.steps = HeartVessels.steps(level, heart, UnderConfig.beatWaveReach(), MOST_VEINS);
            p.faces = p.steps.stream().map(veins -> open(level, veins)).toList();
            p.readAt = now;
        }
        p.front = 0;
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level != of) { // left: let go of the world we were in
            PULSES.clear();
            of = null;
        }
        if (PULSES.isEmpty() || mc.isPaused()) return;
        var eye = mc.gameRenderer.getMainCamera().getPosition();
        PULSES.entrySet().removeIf(e -> {
            Pulse p = e.getValue();
            if (!level.getBlockState(e.getKey()).is(ModDomain.DRAGON_HEART.get())) return true; // taken: the last beat stops where it is
            if (p.front < 0) return level.getGameTime() - p.readAt > 1200;
            double next = p.front + UnderConfig.beatWaveSpeed();
            for (int i = (int) Math.ceil(p.front); i < next && i < p.steps.size(); i++) ring(level, p.steps.get(i), eye);
            p.front = next >= p.steps.size() + UnderConfig.beatWaveLength() ? -1 : next;
            return false;
        });
    }

    private static byte[] open(ClientLevel level, long[] veins) {
        byte[] out = new byte[veins.length];
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0; i < veins.length; i++) out[i] = open(level, veins[i], m);
        return out;
    }

    /** A bit for each side (by 3D data value) of the block at {@code pos} that can be seen. */
    static byte open(ClientLevel level, long pos) {
        return open(level, pos, new BlockPos.MutableBlockPos());
    }

    private static byte open(ClientLevel level, long pos, BlockPos.MutableBlockPos m) {
        byte out = 0;
        for (Direction d : Direction.values())
            if (!level.getBlockState(m.set(pos).move(d)).isSolidRender(level, m)) out |= (byte) (1 << d.get3DDataValue());
        return out;
    }

    /** The lit faces of every beat now running. */
    private static void draw(RenderLevelStageEvent e) {
        Minecraft mc = Minecraft.getInstance();
        double glow = UnderConfig.beatWaveGlow(), tail = UnderConfig.beatWaveLength();
        if (PULSES.isEmpty() || mc.level != of || glow <= 0) return;
        var eye = e.getCamera().getPosition();
        Matrix4f pose = e.getPoseStack().last().pose();
        var buffers = mc.renderBuffers().bufferSource();
        VertexConsumer c = null;
        double range = UnderConfig.beatRange();
        float partial = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        for (Pulse p : PULSES.values()) {
            if (p.front < 0) continue;
            double front = p.front + partial * UnderConfig.beatWaveSpeed();
            for (int i = Math.max(0, (int) Math.ceil(front - tail)); i <= front && i < p.steps.size(); i++) {
                double back = (front - i) / tail; // 0 at the front, 1 at the tail's end
                double fade = Math.min(1, back * tail) * (1 - back) * (1 - back) * (1 - 0.6 * i / p.steps.size()); // weaker the further it has come
                int alpha = (int) (255 * Math.min(1, glow * fade));
                if (alpha < 4) continue;
                if (c == null) c = buffers.getBuffer(RenderType.lightning());
                long[] veins = p.steps.get(i);
                byte[] faces = p.faces.get(i);
                for (int v = 0; v < veins.length; v++) {
                    float x = (float) (BlockPos.getX(veins[v]) + 0.5 - eye.x), y = (float) (BlockPos.getY(veins[v]) + 0.5 - eye.y), z = (float) (BlockPos.getZ(veins[v]) + 0.5 - eye.z);
                    if (x * x + y * y + z * z > range * range) continue;
                    for (Direction d : Direction.values()) if ((faces[v] & 1 << d.get3DDataValue()) != 0) face(c, pose, x, y, z, d, 63, 230, 210, alpha);
                }
            }
        }
        if (c != null) buffers.endBatch(RenderType.lightning());
    }

    /**
     * One side of the block centred on (x, y, z), a hair off its face, wound to be seen from outside. Shader packs with
     * temporal antialiasing shift the terrain and this light by different parts of a pixel, which hides whole sides of it
     * behind the block: under a pack it stands off by more than a pixel's width at its distance.
     */
    static void face(VertexConsumer c, Matrix4f pose, float x, float y, float z, Direction d, int red, int green, int blue, int alpha) {
        float nx = d.getStepX(), ny = d.getStepY(), nz = d.getStepZ();
        float ux = ny, uy = nz, uz = nx; // any side across the normal, and the other across both
        float vx = ny * uz - nz * uy, vy = nz * ux - nx * uz, vz = nx * uy - ny * ux;
        float o = 0.505F + (DeckMesh.shaderPackInUse() ? 0.003F * (float) Math.sqrt(x * x + y * y + z * z) : 0), h = 0.5F;
        for (int k = 0; k < 4; k++) {
            float a = k == 1 || k == 2 ? h : -h, b = k >= 2 ? h : -h;
            c.addVertex(pose, x + nx * o + ux * a + vx * b, y + ny * o + uy * a + vy * b, z + nz * o + uz * a + vz * b).setColor(red, green, blue, alpha);
        }
    }

    /** One ring of the beat: a spark on the open sides of up to {@code beatWaveMotes} of its veins. */
    private static void ring(ClientLevel level, long[] veins, net.minecraft.world.phys.Vec3 eye) {
        RandomSource r = level.random;
        int n = Math.min(veins.length, UnderConfig.beatWaveMotes());
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0; i < n; i++) {
            BlockPos at = BlockPos.of(veins[n == veins.length ? i : r.nextInt(veins.length)]);
            if (at.distToCenterSqr(eye) > 48 * 48) continue;
            Direction d = Direction.getRandom(r);
            for (int k = 0; k < 6 && !level.getBlockState(m.setWithOffset(at, d)).isAir(); k++) d = Direction.from3DDataValue(d.get3DDataValue() + 1);
            if (!level.getBlockState(m).isAir()) continue;
            double x = at.getX() + 0.5 + side(d.getStepX(), r), y = at.getY() + 0.5 + side(d.getStepY(), r), z = at.getZ() + 0.5 + side(d.getStepZ(), r);
            level.addParticle(ParticleTypes.GLOW, true, x, y, z, d.getStepX() * 0.02, d.getStepY() * 0.02, d.getStepZ() * 0.02);
        }
    }

    /** Just off the face on the side's own axis, anywhere along the others. */
    private static double side(int step, RandomSource r) {
        return step != 0 ? step * 0.58 : r.nextDouble() - 0.5;
    }
}
