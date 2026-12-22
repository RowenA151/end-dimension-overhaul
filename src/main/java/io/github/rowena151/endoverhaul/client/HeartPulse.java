package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.registry.ModDomain;
import io.github.rowena151.endoverhaul.under.HeartVessels;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;

/**
 * A cradled Dragon Heart's beat, seen running out through the wood: on each thump a ring of light leaves the cradle and
 * travels along the living Heartvein ({@link HeartVessels}), up the trunk, out along limbs and roots. The server tells
 * the client of the beat (a block event on the Heart), so the light and the sound start together.
 */
public final class HeartPulse {
    private HeartPulse() {}

    private static final DustParticleOptions BLOOD = new DustParticleOptions(new Vector3f(0.55F, 1.0F, 0.93F), 1.5F);

    /** One Heart's vessels as last read, and the age of the beat running through them (-1: at rest). */
    private static final class Pulse {
        List<long[]> steps = List.of();
        long readAt = Long.MIN_VALUE;
        double front = -1;
    }

    private static final Map<BlockPos, Pulse> PULSES = new HashMap<>();
    private static ClientLevel of;

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
    }

    /** A Heart has just beaten at {@code heart}. */
    public static void beat(BlockPos heart) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || UnderConfig.beatWaveMotes() <= 0) return;
        if (of != level) PULSES.clear();
        of = level;
        Pulse p = PULSES.computeIfAbsent(heart.immutable(), h -> new Pulse());
        long now = level.getGameTime();
        // the wood changes seldom (a vein cut or woken): read it again every ten seconds or so, not on every beat
        if (p.readAt == Long.MIN_VALUE || now - p.readAt >= 200 || now < p.readAt) {
            p.steps = HeartVessels.steps(level, heart, UnderConfig.beatWaveReach(), 6000);
            p.readAt = now;
        }
        p.front = 0;
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (PULSES.isEmpty() || mc.isPaused()) return;
        if (level == null || level != of) {
            PULSES.clear();
            return;
        }
        var eye = mc.gameRenderer.getMainCamera().getPosition();
        PULSES.entrySet().removeIf(e -> {
            Pulse p = e.getValue();
            if (!level.getBlockState(e.getKey()).is(ModDomain.DRAGON_HEART.get())) return true; // taken: the last beat stops where it is
            if (p.front < 0) return level.getGameTime() - p.readAt > 1200;
            double next = p.front + UnderConfig.beatWaveSpeed();
            for (int i = (int) Math.ceil(p.front); i < next && i < p.steps.size(); i++) ring(level, p.steps.get(i), eye);
            p.front = next >= p.steps.size() ? -1 : next;
            return false;
        });
    }

    /** One ring of the beat: a mote on the open sides of up to {@code beatWaveMotes} of its veins. */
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
            level.addParticle(r.nextInt(3) == 0 ? ParticleTypes.GLOW : BLOOD, true, x, y, z, d.getStepX() * 0.02, d.getStepY() * 0.02, d.getStepZ() * 0.02);
        }
    }

    /** Just off the face on the side's own axis, anywhere along the others. */
    private static double side(int step, RandomSource r) {
        return step != 0 ? step * 0.58 : r.nextDouble() - 0.5;
    }
}
