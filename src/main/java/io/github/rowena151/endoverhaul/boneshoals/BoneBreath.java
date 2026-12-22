package io.github.rowena151.endoverhaul.boneshoals;

import io.github.rowena151.endoverhaul.config.BoneShoalsConfig;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.fx.Stir;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import io.github.rowena151.endoverhaul.terrain.DragonBones;
import io.github.rowena151.endoverhaul.terrain.DragonBones.Marrow;
import io.github.rowena151.endoverhaul.terrain.Dragonfall;
import io.github.rowena151.endoverhaul.worldgen.DragonfallSource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * The breath still in a fallen dragon's bones. While a player is in the Bone Shoals, every {@code marrow.breathTicks} a light runs through the
 * marrow from the tail to the skull, some of it swells full, and the jaws let the breath go. When it does so comes from the game's own clock and
 * the fall's seed, so nothing is saved.
 */
public final class BoneBreath {
    private BoneBreath() {}

    /** One skeleton with players at it. {@code full}: how much of its marrow is full now. */
    private static final class Run {
        final DragonBones bones;
        long seen;
        int full;

        Run(DragonBones bones) {
            this.bones = bones;
        }
    }

    private static final Map<Dragonfall.Site, Run> RUNS = new HashMap<>();
    /** Ticks between looks for players at a fall, and how long the breath goes on blowing. */
    private static final int LOOK = 20, BLOW = 34;

    public static void onStopped(ServerStoppedEvent e) {
        RUNS.clear();
    }

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        long now = level.getGameTime();
        if (now % LOOK == 0) look(level, now);
        if (RUNS.isEmpty()) return;
        RUNS.values().removeIf(r -> now - r.seen > LOOK);
        for (Run r : RUNS.values()) tick(level, r, now);
    }

    private static void look(ServerLevel level, long now) {
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null) return;
        for (ServerPlayer p : level.players()) {
            if (p.getY() > UnderConfig.biomeTop() + 24) continue;
            Dragonfall.Site site = DragonfallSource.at(l, p.getBlockX(), p.getBlockZ(), 24);
            if (site == null) continue;
            Run r = RUNS.get(site);
            if (r == null) {
                RUNS.put(site, r = new Run(DragonfallSource.bones(l, site)));
                settle(level, r, now);
            }
            r.seen = now;
        }
    }

    /** Where in its breath a skeleton is, ticks. */
    public static int phase(Dragonfall.Site site, long now) {
        return (int) Math.floorMod(now + site.seed(), (long) BoneShoalsConfig.breathTicks());
    }

    /** Which of {@code all} the light passes in the tick it has gone {@code t} ticks: from the first index to before the second. */
    static int[] passed(List<Marrow> all, int t) {
        double travel = BoneShoalsConfig.travelTicks();
        return new int[] {from(all, t / travel), from(all, (t + 1) / travel)};
    }

    private static int from(List<Marrow> all, double when) {
        int lo = 0, hi = all.size();
        while (lo < hi) {
            int mid = lo + hi >>> 1;
            if (all.get(mid).when() < when) lo = mid + 1;
            else hi = mid;
        }
        return lo;
    }

    /** Marrow left lit when the last player went, or lit since in a chunk that was away, goes dim; what is full is counted. */
    private static void settle(ServerLevel level, Run r, long now) {
        int phase = phase(r.bones.site(), now);
        r.full = 0;
        double travel = BoneShoalsConfig.travelTicks();
        for (Marrow m : r.bones.allMarrow()) {
            BlockPos at = new BlockPos(m.x(), m.y(), m.z());
            if (!level.isLoaded(at)) continue;
            BlockState s = level.getBlockState(at);
            if (!(s.getBlock() instanceof MarrowBoneBlock)) continue;
            double since = phase - m.when() * travel;
            if (s.getValue(MarrowBoneBlock.MARROW) == MarrowBoneBlock.FULL) r.full++;
            else if (s.getValue(MarrowBoneBlock.MARROW) == MarrowBoneBlock.LIT && (since < 0 || since > BoneShoalsConfig.glowTicks())) set(level, at, s, MarrowBoneBlock.DIM);
        }
    }

    private static void set(ServerLevel level, BlockPos at, BlockState s, int marrow) {
        level.setBlock(at, s.setValue(MarrowBoneBlock.MARROW, marrow), Block.UPDATE_CLIENTS);
    }

    private static void tick(ServerLevel level, Run r, long now) {
        step(level, r, phase(r.bones.site(), now));
    }

    private static void step(ServerLevel level, Run r, int t) {
        int travel = BoneShoalsConfig.travelTicks(), glow = BoneShoalsConfig.glowTicks();
        List<Marrow> all = r.bones.allMarrow();
        if (t == 0) settle(level, r, -r.bones.site().seed()); // a fresh count as each breath begins
        // the last of it, exactly 1, goes with the last tick
        if (t <= travel) {
            int[] lit = passed(all, t);
            for (int i = lit[0]; i < lit[1]; i++) light(level, r, all.get(i));
            int creak = BoneShoalsConfig.creakTicks();
            if (creak > 0 && t % creak == creak / 2 && lit[0] < all.size()) {
                Marrow m = all.get(lit[0]);
                level.playSound(null, m.x() + 0.5, m.y() + 0.5, m.z() + 0.5, ModSounds.BONE_CREAK.get(), SoundSource.AMBIENT, 2.2F, 0.75F + 0.35F * t / travel + level.random.nextFloat() * 0.1F);
            }
        }
        if (t >= glow && t <= travel + glow) {
            int[] out = passed(all, t - glow);
            for (int i = out[0]; i < out[1]; i++) {
                BlockPos at = new BlockPos(all.get(i).x(), all.get(i).y(), all.get(i).z());
                if (!level.isLoaded(at)) continue;
                BlockState s = level.getBlockState(at);
                if (s.getBlock() instanceof MarrowBoneBlock && s.getValue(MarrowBoneBlock.MARROW) == MarrowBoneBlock.LIT) set(level, at, s, MarrowBoneBlock.DIM);
            }
        }
        double[] j = r.bones.mouth(), f = r.bones.facing();
        Vec3 jaws = new Vec3(j[0], j[1], j[2]), way = new Vec3(f[0], 0.12, f[1]).normalize();
        if (!level.isLoaded(BlockPos.containing(jaws))) return;
        // drawn in as the light comes up the neck, and let go
        if (t >= travel - 60 && t < travel && t % 3 == 0) Stir.inhale(level, jaws.add(way.scale(5)), 7, (t - travel + 60) / 60.0, jaws);
        if (t == travel - 46) level.playSound(null, jaws.x, jaws.y, jaws.z, ModSounds.BONE_INHALE.get(), SoundSource.AMBIENT, 3.0F, 1.0F);
        if (t == travel) level.playSound(null, jaws.x, jaws.y, jaws.z, ModSounds.BONE_BREATH.get(), SoundSource.AMBIENT, 4.0F, 0.95F + level.random.nextFloat() * 0.1F);
        if (t >= travel && t < travel + BLOW) blow(level, jaws, way, 1 - (t - travel) / (double) BLOW);
    }

    private static void light(ServerLevel level, Run r, Marrow m) {
        BlockPos at = new BlockPos(m.x(), m.y(), m.z());
        if (!level.isLoaded(at)) return;
        BlockState s = level.getBlockState(at);
        if (!(s.getBlock() instanceof MarrowBoneBlock) || s.getValue(MarrowBoneBlock.MARROW) == MarrowBoneBlock.FULL) return;
        boolean full = r.full < BoneShoalsConfig.fullMost() && level.random.nextDouble() < BoneShoalsConfig.fullChance();
        if (full) r.full++;
        set(level, at, s, full ? MarrowBoneBlock.FULL : MarrowBoneBlock.LIT);
    }

    /** The breath leaves the jaws, and pushes whoever stands before them. */
    private static void blow(ServerLevel level, Vec3 jaws, Vec3 way, double power) {
        int reach = BoneShoalsConfig.blowReach();
        if (reach <= 0) return;
        var r = level.random;
        // it rolls out from the jaws as far as it has got, wider as it goes, thin at its far end
        double front = reach * Math.min(1, (1 - power) * 2.6 + 0.15);
        for (int i = 0; i < 7; i++) {
            double far = front * Math.sqrt(r.nextDouble()), wide = 0.45 + far * 0.13;
            Vec3 off = new Vec3(r.nextGaussian() * wide, r.nextGaussian() * wide * 0.7, r.nextGaussian() * wide);
            puff(level, i < 4 ? ModWeather.BILLOW.get() : ModWeather.ABYSS_BREATH.get(), jaws.add(way.scale(far)).add(off), way.add(off.scale(0.12)), 0.12 + 0.5 * power * (1 - 0.6 * far / reach));
        }
        Vec3 end = jaws.add(way.scale(reach));
        for (Entity e : level.getEntities((Entity) null, new AABB(jaws, end).inflate(5), x -> x.isPushable() || x instanceof Player)) {
            Vec3 d = e.getBoundingBox().getCenter().subtract(jaws);
            double far = d.dot(way), off = d.subtract(way.scale(far)).length();
            if (far < -1 || far > reach || off > 2.5 + far * 0.25 || e.isSpectator() || e instanceof Player p && p.getAbilities().flying) continue;
            double push = BoneShoalsConfig.blowPush() * 0.14 * power * (1 - 0.7 * Math.max(0, far) / reach);
            e.push(way.x * push, push * 0.25, way.z * push);
            e.hurtMarked = true;
        }
    }

    private static void puff(ServerLevel level, ParticleOptions p, Vec3 at, Vec3 to, double speed) {
        for (ServerPlayer who : level.players()) if (who.distanceToSqr(at) < 128 * 128) level.sendParticles(who, p, true, at.x, at.y, at.z, 0, to.x, to.y, to.z, speed);
    }

    /** Runs ticks {@code from} to before {@code to} of one breath of {@code bones} at once (tests). */
    public static void runForTests(ServerLevel level, DragonBones bones, int from, int to) {
        Run r = new Run(bones);
        for (int t = from; t < to; t++) step(level, r, t);
    }
}
