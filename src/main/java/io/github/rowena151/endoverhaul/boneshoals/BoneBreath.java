package io.github.rowena151.endoverhaul.boneshoals;

import io.github.rowena151.endoverhaul.config.BoneShoalsConfig;
import io.github.rowena151.endoverhaul.config.KnuckleboneConfig;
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
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * The breath still in a fallen dragon's bones. It comes from the {@link BreathBoneBlock Breath Bones} in its chest and throat: with some of them
 * mined it blows weaker, and with none left the dragon never breathes again (one put back starts it). While a player is in the Bone Shoals, every {@code marrow.breathTicks} a light runs through the
 * marrow from the tail to the skull, some of it swells full, and the jaws let the breath go. When it does so comes from the game's own clock and
 * the fall's seed, so nothing is saved.
 */
public final class BoneBreath {
    private BoneBreath() {}

    /** One skeleton with players at it. {@code full}: which of its marrow was full when last seen, by its place in the list. */
    private static final class Run {
        final DragonBones bones;
        long seen;
        final BitSet full = new BitSet();

        Run(DragonBones bones) {
            this.bones = bones;
        }
    }

    private static final Map<Dragonfall.Site, Run> RUNS = new HashMap<>();
    /** Ticks between looks for players at a fall. */
    private static final int LOOK = 20;

    public static void onStopped(ServerStoppedEvent e) {
        RUNS.clear();
    }

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END || !level.tickRateManager().runsNormally()) return;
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
        int out = BoneShoalsConfig.travelTicks();
        breathing(level, r.bones, phase >= out - BoneShoalsConfig.inhaleTicks() && phase < out + BoneShoalsConfig.blowTicks());
        double travel = BoneShoalsConfig.travelTicks();
        List<Marrow> all = r.bones.allMarrow();
        for (int i = 0; i < all.size(); i++) {
            Marrow m = all.get(i);
            BlockPos at = new BlockPos(m.x(), m.y(), m.z());
            BlockState s = state(level, at);
            if (s == null) continue;
            boolean bone = s.getBlock() instanceof MarrowBoneBlock;
            r.full.set(i, bone && s.getValue(MarrowBoneBlock.MARROW) == MarrowBoneBlock.FULL);
            double since = phase - m.when() * travel;
            if (bone && s.getValue(MarrowBoneBlock.MARROW) == MarrowBoneBlock.LIT && (since < 0 || since > BoneShoalsConfig.glowTicks())) set(level, at, s, MarrowBoneBlock.DIM);
        }
    }

    /** The block at {@code at}, or null where its chunk isn't there yet: {@code isLoaded} says yes to one still being made, and asking that one would hold the tick up. */
    @Nullable
    static BlockState state(ServerLevel level, BlockPos at) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(at.getX() >> 4, at.getZ() >> 4);
        return chunk == null ? null : chunk.getBlockState(at);
    }

    /** Known shape: the neighbours are not asked, one of them may lie in a chunk that isn't there. */
    private static void set(ServerLevel level, BlockPos at, BlockState s, int marrow) {
        level.setBlock(at, s.setValue(MarrowBoneBlock.MARROW, marrow), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private static void tick(ServerLevel level, Run r, long now) {
        step(level, r, phase(r.bones.site(), now));
    }

    /** The Knucklebones by {@code m} knock on their houses as the light goes by, the nearest first. */
    static void drum(ServerLevel level, Marrow m) {
        int r = KnuckleboneConfig.drumRange();
        if (r <= 0) return;
        Vec3 at = new Vec3(m.x() + 0.5, m.y() + 0.5, m.z() + 0.5);
        for (Knucklebone k : level.getEntitiesOfClass(Knucklebone.class, AABB.ofSize(at, 2 * r, 2 * r, 2 * r))) k.company().breathPasses((int) (k.position().distanceTo(at) * 3));
    }

    private static void step(ServerLevel level, Run r, int t) {
        int travel = BoneShoalsConfig.travelTicks(), glow = BoneShoalsConfig.glowTicks();
        List<Marrow> all = r.bones.allMarrow();
        double breath = share(level, r.bones);
        if (t == 0) settle(level, r, -r.bones.site().seed()); // a fresh count as each breath begins
        // the last of it, exactly 1, goes with the last tick
        if (t <= travel && breath > 0) {
            int[] lit = passed(all, t);
            for (int i = lit[0]; i < lit[1]; i++) light(level, r, i, breath);
            if (t % 4 == 0 && lit[0] < all.size()) drum(level, all.get(lit[0]));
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
                BlockState s = state(level, at);
                if (s != null && s.getBlock() instanceof MarrowBoneBlock && s.getValue(MarrowBoneBlock.MARROW) == MarrowBoneBlock.LIT) set(level, at, s, MarrowBoneBlock.DIM);
            }
        }
        if (t == Math.max(0, travel - BoneShoalsConfig.inhaleTicks())) breathing(level, r.bones, true);
        if (t == travel + BoneShoalsConfig.blowTicks()) breathing(level, r.bones, false);
        if (breath <= 0) return;
        double[] j = r.bones.mouth(), f = r.bones.facing();
        Vec3 jaws = new Vec3(j[0], j[1], j[2]), way = new Vec3(f[0], -0.14, f[1]).normalize(); // down onto the ground before the jaws, where people stand
        if (state(level, BlockPos.containing(jaws)) == null) return;
        int inhale = BoneShoalsConfig.inhaleTicks(), blow = BoneShoalsConfig.blowTicks();
        // drawn in as the light comes up the neck, and let go
        if (t >= travel - inhale && t < travel && t % 3 == 0) Stir.inhale(level, jaws.add(way.scale(5)), 7, breath * (t - travel + inhale) / inhale, jaws);
        if (t == Math.max(0, travel - 46)) level.playSound(null, jaws.x, jaws.y, jaws.z, ModSounds.BONE_INHALE.get(), SoundSource.AMBIENT, (float) (1 + 2 * breath), 1.0F);
        if (t == travel) level.playSound(null, jaws.x, jaws.y, jaws.z, ModSounds.BONE_BREATH.get(), SoundSource.AMBIENT, (float) (1 + 3 * breath), 0.95F + level.random.nextFloat() * 0.1F);
        if (t >= travel && t < travel + blow) blow(level, jaws, way, 1 - (t - travel) / (double) blow, BoneShoalsConfig.blowReach() * (0.4 + 0.6 * breath), BoneShoalsConfig.blowPush() * breath, 7, 3);
    }

    /** How much of its breath the dragon still has: the share of its Breath Bones that are there. One in a chunk that is away counts as there. */
    static double share(ServerLevel level, DragonBones bones) {
        var lungs = bones.lungs();
        int left = 0;
        for (DragonBones.Lung l : lungs) {
            BlockState s = state(level, new BlockPos(l.x(), l.y(), l.z()));
            if (s == null || s.getBlock() instanceof BreathBoneBlock) left++;
        }
        return lungs.isEmpty() ? 0 : left / (double) lungs.size();
    }

    private static void breathing(ServerLevel level, DragonBones bones, boolean on) {
        for (DragonBones.Lung l : bones.lungs()) {
            BlockPos at = new BlockPos(l.x(), l.y(), l.z());
            BlockState s = state(level, at);
            if (s != null && s.getBlock() instanceof BreathBoneBlock && s.getValue(BreathBoneBlock.BREATHING) != on)
                level.setBlock(at, s.setValue(BreathBoneBlock.BREATHING, on), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    /** Whether {@code pos} is where a fallen dragon had a Breath Bone: one there breathes with the dragon, not by itself. */
    static boolean inADragon(ServerLevel level, BlockPos pos) {
        ClusterLattice l = level.dimension() == Level.END ? EndLattice.activeOrNull() : null;
        Dragonfall.Site site = l == null || pos.getY() > DragonBones.TOP ? null : DragonfallSource.at(l, pos.getX(), pos.getZ(), 24);
        return site != null && DragonfallSource.bones(l, site).lungs().contains(new DragonBones.Lung(pos.getX(), pos.getY(), pos.getZ()));
    }

    private static void light(ServerLevel level, Run r, int i, double breath) {
        Marrow m = r.bones.allMarrow().get(i);
        BlockPos at = new BlockPos(m.x(), m.y(), m.z());
        BlockState s = state(level, at);
        if (s == null || !(s.getBlock() instanceof MarrowBoneBlock) || s.getValue(MarrowBoneBlock.MARROW) == MarrowBoneBlock.FULL) return;
        boolean full = r.full.cardinality() < BoneShoalsConfig.fullMost() && level.random.nextDouble() < BoneShoalsConfig.fullChance() * breath;
        if (full) r.full.set(i);
        set(level, at, s, full ? MarrowBoneBlock.FULL : MarrowBoneBlock.LIT);
    }

    /** One tick of a breath out of {@code jaws}: {@code puffs} of it are seen, and whoever stands before them,
     * within {@code wide} blocks of its middle at the mouth, is pushed. Loose items fly only before a mouth as small as a bone's: the dragon's
     * would blow a kill's drops off the island. */
    static void blow(ServerLevel level, Vec3 jaws, Vec3 way, double power, double reach, double hard, int puffs, double wide) {
        if (reach <= 0) return;
        var r = level.random;
        // it rolls out from the jaws as far as it has got, wider as it goes, thin at its far end
        double front = reach * Math.min(1, (1 - power) * 2.6 + 0.15);
        for (int i = 0; i < puffs; i++) {
            double far = front * Math.sqrt(r.nextDouble()), out = 0.45 + far * 0.13;
            Vec3 off = new Vec3(r.nextGaussian() * out, r.nextGaussian() * out * 0.7, r.nextGaussian() * out);
            puff(level, i < puffs * 4 / 7 ? ModWeather.BILLOW.get() : ModWeather.ABYSS_BREATH.get(), jaws.add(way.scale(far)).add(off), way.add(off.scale(0.12)), 0.12 + 0.5 * power * (1 - 0.6 * far / reach));
        }
        boolean small = wide < 1;
        Vec3 end = jaws.add(way.scale(reach));
        for (Entity e : level.getEntities((Entity) null, new AABB(jaws, end).inflate(5), x -> x.isPushable() || x instanceof Player || small && x instanceof net.minecraft.world.entity.item.ItemEntity)) {
            Vec3 d = e.getBoundingBox().getCenter().subtract(jaws);
            double far = d.dot(way), off = d.subtract(way.scale(far)).length();
            if (far < (small ? -0.3 : -1) || far > reach || off > wide + far * 0.25 || e.isSpectator() || e instanceof Player p && p.getAbilities().flying) continue;
            if (small && level.clip(new ClipContext(jaws, e.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e)).getType() != HitResult.Type.MISS) continue; // behind a wall
            double push = hard * power * (1 - 0.7 * Math.max(0, far) / reach);
            e.push(way.x * push, Math.abs(way.y) > 0.5 ? way.y * push : push * 0.25, way.z * push);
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
