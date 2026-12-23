package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.config.HushedConfig;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SculkChargeParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.GameEventTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * The sculk round a sunk ring carries noise to it: a player who makes a sound on sculk (whatever a Sculk Sensor would hear, so
 * not a sneaking step) sends a charge running over the ground to the nearest {@link SunkRing}, where the souls stir. Whoever
 * follows it finds the ring. It does nothing else, and once the catalyst in the ring's middle is gone the sculk is silent.
 */
public final class HushCharge {
    private HushCharge() {}

    /** One charge on its way: the block it is on (the ground, not the air over it), where it goes, what it has left. */
    private static final class Run {
        final ServerLevel level;
        final BlockPos heart;
        BlockPos at;
        int left, souls;

        Run(ServerLevel level, BlockPos at, BlockPos heart, int left) {
            this.level = level;
            this.at = at;
            this.heart = heart;
            this.left = left;
        }
    }

    private static int stirred;
    private static final int MOST = 24, SOUL_TICKS = 50;
    private static final List<Run> RUNS = new ArrayList<>();
    /** When each player may next send one (game time). */
    private static final Map<UUID, Long> NEXT = new HashMap<>();

    public static void onGameEvent(VanillaGameEvent e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END || e.getEventPosition().y >= UnderConfig.veilTop()) return;
        Player who = e.getCause() instanceof Player p ? p : e.getCause() instanceof Projectile shot && shot.getOwner() instanceof Player p ? p : null;
        if (who == null || who.isSpectator() || HushedConfig.chargeReach() <= 0 || !e.getVanillaEvent().is(GameEventTags.VIBRATIONS)) return;
        if (who == e.getCause() && who.isSteppingCarefully() && e.getVanillaEvent().is(GameEventTags.IGNORE_VIBRATIONS_SNEAKING)) return;
        long now = level.getGameTime();
        // the clock may have been set back: a wait longer than one can be is an old one
        Long next = NEXT.get(who.getUUID());
        if (next != null && now < next && next - now <= HushedConfig.chargeWait()) return;
        BlockPos ground = sculkUnder(level, BlockPos.containing(e.getEventPosition()));
        if (ground == null) return;
        NEXT.put(who.getUUID(), now + HushedConfig.chargeWait());
        SunkRing.Site ring = SunkRing.nearest(EndLattice.get(level.getServer()), ground.getX(), ground.getZ(), HushedConfig.chargeReach());
        if (ring != null && Math.abs(ring.floor() - ground.getY()) < HushedConfig.chargeReach()) send(level, ground, ring.heart());
    }

    /** The sculk a noise at {@code at} was made on, if it was. */
    @Nullable
    private static BlockPos sculkUnder(ServerLevel level, BlockPos at) {
        for (int k = 0; k <= 2; k++) {
            BlockPos p = at.below(k);
            BlockState s = level.getBlockState(p);
            if (s.is(Blocks.SCULK) || s.is(Blocks.SCULK_CATALYST)) return p;
            if (s.isSolidRender(level, p)) return null;
        }
        return null;
    }

    /** Sends a charge from the ground block {@code from} to the catalyst at {@code heart}, unless too many are out. */
    public static boolean send(ServerLevel level, BlockPos from, BlockPos heart) {
        if (RUNS.size() >= MOST || !level.isLoaded(heart) || !level.getBlockState(heart).is(Blocks.SCULK_CATALYST)) return false;
        if (from.distManhattan(heart) < 5) return false; // it is there already
        RUNS.add(new Run(level, from.immutable(), heart.immutable(), from.distManhattan(heart) * 2 + 8));
        level.playSound(null, from, SoundEvents.SCULK_BLOCK_CHARGE, SoundSource.BLOCKS, 1, 0.8F + level.random.nextFloat() * 0.3F);
        return true;
    }

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (RUNS.isEmpty() || !(e.getLevel() instanceof ServerLevel level)) return;
        for (Iterator<Run> i = RUNS.iterator(); i.hasNext(); ) {
            Run r = i.next();
            if (r.level == level && !go(r)) i.remove();
        }
    }

    /** Moves one on; false once it is over. */
    private static boolean go(Run r) {
        ServerLevel level = r.level;
        if (r.souls > 0) return stir(r);
        if (level.getGameTime() % HushedConfig.chargePace() != 0) return true;
        RandomSource rnd = level.random;
        BlockPos next = --r.left <= 0 ? null : step(level, r.at, r.heart, rnd);
        if (next == null) {
            // a gap it can't cross: it goes out there
            pop(level, r.at, 6);
            return false;
        }
        r.at = next;
        double x = next.getX() + 0.5, y = next.getY() + 1.05, z = next.getZ() + 0.5;
        level.sendParticles(new SculkChargeParticleOptions(rnd.nextFloat() * 6.28F), x, y, z, 5, 0.3, 0.05, 0.3, 0);
        level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, x, y + 0.1, z, 7, 0.35, 0.15, 0.35, 0.03);
        if (rnd.nextInt(4) == 0) level.playSound(null, next, SoundEvents.SCULK_BLOCK_CHARGE, SoundSource.BLOCKS, 0.5F, 0.9F + rnd.nextFloat() * 0.4F);
        if (Math.abs(next.getX() - r.heart.getX()) > 1 || Math.abs(next.getZ() - r.heart.getZ()) > 1) return true;
        if (!level.getBlockState(r.heart).is(Blocks.SCULK_CATALYST)) return false;
        r.souls = SOUL_TICKS;
        stirred++;
        level.playSound(null, r.heart, SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.BLOCKS, 2, 0.6F + rnd.nextFloat() * 0.2F);
        return true;
    }

    /** Souls rise round the ring for a few seconds, tall enough to be seen from where the noise was made. */
    private static boolean stir(Run r) {
        RandomSource rnd = r.level.random;
        for (int k = 0; k < 2; k++) {
            double a = rnd.nextDouble() * Math.PI * 2, d = 1.5 + rnd.nextDouble() * 4;
            r.level.sendParticles(ParticleTypes.SCULK_SOUL, r.heart.getX() + 0.5 + Math.cos(a) * d, r.heart.getY() + 1.6 + rnd.nextDouble() * 3, r.heart.getZ() + 0.5 + Math.sin(a) * d,
                    0, 0, 1, 0, 0.12);
        }
        return --r.souls > 0;
    }

    private static void pop(ServerLevel level, BlockPos at, int n) {
        level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, at.getX() + 0.5, at.getY() + 1.1, at.getZ() + 0.5, n, 0.3, 0.1, 0.3, 0.03);
    }

    /** The next ground block toward {@code heart}: the straightest of the ways that lead nearer and have ground. */
    @Nullable
    private static BlockPos step(ServerLevel level, BlockPos at, BlockPos heart, RandomSource rnd) {
        BlockPos best = null;
        double least = dist(at, heart, 0, 0);
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                double d = dist(at, heart, dx, dz);
                if (d >= dist(at, heart, 0, 0)) continue;
                d += rnd.nextDouble() * 0.6; // it wavers
                if (best != null && d >= least) continue;
                BlockPos g = ground(level, at.offset(dx, 0, dz));
                if (g == null) continue;
                least = d;
                best = g;
            }
        return best;
    }

    private static double dist(BlockPos at, BlockPos heart, int dx, int dz) {
        return Math.hypot(at.getX() + dx - heart.getX(), at.getZ() + dz - heart.getZ());
    }

    /** The top of the ground in {@code at}'s column, up to 3 higher or 4 lower. */
    @Nullable
    private static BlockPos ground(ServerLevel level, BlockPos at) {
        if (!level.isLoaded(at)) return null;
        for (int k = 3; k >= -4; k--) {
            BlockPos p = at.above(k);
            if (level.getBlockState(p).isFaceSturdy(level, p, net.minecraft.core.Direction.UP) && !level.getBlockState(p.above()).isSolidRender(level, p.above())) return p;
        }
        return null;
    }

    /** How many are on their way or stirring a ring (tests). */
    public static int out() {
        return RUNS.size();
    }

    /** How many have reached a ring (tests). */
    public static int stirred() {
        return stirred;
    }

    public static void onStopped(ServerStoppedEvent e) {
        RUNS.clear();
        NEXT.clear();
    }
}
