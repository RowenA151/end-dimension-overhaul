package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.block.DragonHeartBlock;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.domain.HeartRegistry;
import io.github.rowena151.endoverhaul.domain.LifeSpots;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModDomain;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * The Heart Hollows' life (plan Dec 21): a cradled Dragon Heart is a life source ({@link LifeSpots}). A natural hollow
 * (known from the seed, {@link CaveSites}) gives {@code heartHollow.lifeStrength} out to {@code lifeRadius} while its
 * Heart sits in the cradle; taken, its life fades over {@code fadeDays}; any Heart set back relights it over
 * {@code returnDays}. A player-built cradle (a Heart on a 3x3 plate of living Heartvein) gives
 * {@code cradleLifeStrength} out to {@code cradleLifeRadius}. The radius is fixed: nothing spreads. Every cradled Heart
 * beats ({@code beatTicks}): its plate lights up and thumps.
 *
 * <p>The natural Heart is set in world gen, where {@code onPlace} does not run: it joins the {@link HeartRegistry} when
 * its chunk loads (main thread). Whether a hollow's Heart is in place is kept in {@link State} (taken and relit times),
 * so its life is known without loading the chunk.
 */
public final class HeartHollows {
    private HeartHollows() {}

    /** The Heart's place in a hollow's cradle: in the Heart Tree's trunk, {@code cradleHeight} over the floor. */
    public static BlockPos cradle(CaveSites.Site s) {
        // low in the tree ({@code cradleHeight}), so the Heart reads over its plate from the chamber floor
        return new BlockPos(s.x(), s.floor() + Math.max(3, Math.min(UnderConfig.cradleHeight(), s.h() - 6)), s.z());
    }

    private static int kind(CaveSites sites) {
        return CaveBiomeDensity.kindIndex(sites, UnderBiomes.HEART_HOLLOW);
    }

    /** The natural hollows whose centre lies within {@code reach} of End (x, z). */
    public static List<CaveSites.Site> near(ClusterLattice l, double x, double z, double reach) {
        CaveSites sites = CaveBiomeDensity.sites(l);
        int k = kind(sites);
        List<CaveSites.Site> out = new ArrayList<>();
        if (k < 0) return out;
        int cell = sites.kinds().get(k).cell();
        for (int cx = (int) Math.floor((x - reach) / cell); cx <= (int) Math.floor((x + reach) / cell); cx++)
            for (int cz = (int) Math.floor((z - reach) / cell); cz <= (int) Math.floor((z + reach) / cell); cz++) {
                CaveSites.Site s = sites.site(k, cx, cz);
                if (s != null && Math.hypot(s.x() - x, s.z() - z) <= reach) out.add(s);
            }
        return out;
    }

    /** The natural hollow whose cradle is {@code pos}, or null. */
    public static CaveSites.Site at(ClusterLattice l, BlockPos pos) {
        for (CaveSites.Site s : near(l, pos.getX(), pos.getZ(), 4)) if (cradle(s).equals(pos)) return s;
        return null;
    }

    private static long key(CaveSites.Site s) {
        return BlockPos.asLong(s.x(), 0, s.z());
    }

    // ---- the state: when each hollow's Heart was taken or set back ----

    public static final class State extends SavedData {
        public static final String NAME = "endoverhaul_heart_hollows";
        final Map<Long, long[]> times = new HashMap<>(); // {takenAt, relitAt}, -1 when never

        public static State get(ServerLevel level) {
            return level.getServer().overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(State::new, State::load), NAME);
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            CompoundTag t = new CompoundTag();
            for (var e : times.entrySet()) t.putLongArray(Long.toString(e.getKey()), e.getValue());
            tag.put("hollows", t);
            return tag;
        }

        private static State load(CompoundTag tag, HolderLookup.Provider registries) {
            State s = new State();
            CompoundTag t = tag.getCompound("hollows");
            for (String k : t.getAllKeys()) s.times.put(Long.parseLong(k), t.getLongArray(k));
            return s;
        }
    }

    /** How much of a hollow's life is there now, 0..1: 1 untouched; fading after its Heart was taken; climbing after one was set back. */
    public static double strength(ServerLevel level, CaveSites.Site s) {
        return strength(level.getGameTime(), State.get(level).times.get(key(s)), UnderConfig.hollowFadeDays() * 24000, UnderConfig.hollowReturnDays() * 24000);
    }

    /** {@link #strength(ServerLevel, CaveSites.Site)} from the times kept ({takenAt, relitAt}, null or -1: never) and the fade and return in ticks. */
    public static double strength(long now, long[] t, double fade, double back) {
        if (t == null || t[0] < 0) return 1;
        double left = fade <= 0 ? 0 : Math.max(0, 1 - (now - t[0]) / fade);
        if (t[1] < t[0]) return left;
        double leftAtRelight = fade <= 0 ? 0 : Math.max(0, 1 - (t[1] - t[0]) / fade);
        return back <= 0 ? 1 : Math.min(1, leftAtRelight + (now - t[1]) / back);
    }

    /** Whether a hollow's Heart is in its cradle (never taken, or set back since). */
    public static boolean lit(ServerLevel level, CaveSites.Site s) {
        long[] t = State.get(level).times.get(key(s));
        return t == null || t[0] < 0 || t[1] >= t[0];
    }

    /** Whether {@code pos} lies in (or in the walls or way in of) a Heart Hollow whose Heart is in its cradle. */
    public static boolean fedByHollow(ServerLevel level, BlockPos pos) {
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null || level.dimension() != Level.END) return false;
        for (CaveSites.Site s : near(l, pos.getX(), pos.getZ(), veinsReach(l))) if (lit(level, s)) return true;
        return false;
    }

    /** How far from a hollow's middle its own veins may grow, blocks. */
    private static double veinsReach(ClusterLattice l) {
        CaveSites sites = CaveBiomeDensity.sites(l);
        int k = kind(sites);
        return k < 0 ? 0 : sites.kinds().get(k).rMax() * 1.2 + 6;
    }

    /** A Dragon Heart was placed or removed at {@code pos} (from {@link io.github.rowena151.endoverhaul.block.DragonHeartBlock}). */
    public static void onHeart(ServerLevel level, BlockPos pos, boolean placed) {
        cradleCache.clear();
        io.github.rowena151.endoverhaul.life.LifeEpoch.bump();
        if (level.dimension() != Level.END) return;
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null) return;
        CaveSites.Site s = at(l, pos);
        if (s == null) return;
        State st = State.get(level);
        long[] t = st.times.computeIfAbsent(key(s), q -> new long[] {-1, -1});
        if (placed) {
            if (t[0] >= 0 && t[1] < t[0]) t[1] = level.getGameTime();
        } else if (t[0] < 0 || t[1] >= t[0]) {
            // taken again after a relight: fade on from the life it has climbed back to, not from full
            long now = level.getGameTime();
            double fade = UnderConfig.hollowFadeDays() * 24000;
            double left = strength(now, t[0] < 0 ? null : t, fade, UnderConfig.hollowReturnDays() * 24000);
            t[0] = fade <= 0 ? now : now - Math.round((1 - left) * fade);
            t[1] = -1;
        }
        st.setDirty();
    }

    // ---- player-built cradles ----

    /** A vein was woken: cradles are checked again. */
    public static void onVeinWoken() {
        cradleCache.clear();
        io.github.rowena151.endoverhaul.life.LifeEpoch.bump();
    }

    private static final Map<Long, long[]> cradleCache = new java.util.concurrent.ConcurrentHashMap<>(); // pos -> {checkedAt, cradled}

    /** Whether the Heart at {@code pos} sits on a 3x3 plate of living Heartvein. */
    public static boolean cradled(Level level, BlockPos pos) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                BlockState b = level.getBlockState(pos.offset(dx, -1, dz));
                if (!b.is(ModUnder.HEARTVEIN.get()) || b.getValue(HeartveinBlock.SPENT)) return false;
            }
        return true;
    }

    /** {@link #cradled}, checked at most every {@code cradleRefreshTicks} and only while the Heart's chunk is loaded. */
    static boolean cradledCached(ServerLevel level, BlockPos pos) {
        long now = level.getGameTime();
        long[] c = cradleCache.get(pos.asLong());
        if (c != null && now - c[0] < UnderConfig.cradleRefreshTicks()) return c[1] == 1;
        boolean loaded = level.isLoaded(pos);
        boolean v = loaded ? cradled(level, pos) : c != null && c[1] == 1;
        cradleCache.put(pos.asLong(), new long[] {now, v ? 1 : 0});
        return v;
    }

    private static List<BlockPos> heartsCache = List.of();
    private static long heartsAt = Long.MIN_VALUE / 2;

    public static List<BlockPos> hearts(ServerLevel level) {
        long now = level.getGameTime();
        if (now - heartsAt >= UnderConfig.cradleRefreshTicks() || now < heartsAt) {
            heartsCache = HeartRegistry.get(level.getServer()).in(level.dimension().location().toString());
            heartsAt = now;
        }
        return heartsCache;
    }

    /** The life the Heart Hollows and cradles hold at End (x, z), 0..1 (a {@link LifeSpots} provider). */
    public static double life(ServerLevel level, double x, double z) {
        if (level.dimension() != Level.END) return 0;
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null) return 0;
        var shape = EndOverhaulConfig.lifeShape();
        double best = 0;
        int r = UnderConfig.hollowLifeRadius();
        for (CaveSites.Site s : near(l, x, z, r * shape.cutoff() + 1)) {
            double st = strength(level, s);
            if (st > 0) best = Math.max(best, UnderConfig.hollowLife() * st * shape.at(Math.hypot(x - s.x() - 0.5, z - s.z() - 0.5), r));
        }
        int cr = UnderConfig.cradleLifeRadius();
        double reach = cr * shape.cutoff() + 1;
        for (BlockPos h : hearts(level)) {
            double d = Math.hypot(x - h.getX() - 0.5, z - h.getZ() - 0.5);
            if (d > reach || at(l, h) != null || !cradledCached(level, h)) continue;
            best = Math.max(best, UnderConfig.cradleLife() * shape.at(d, cr));
        }
        return Math.min(1, best);
    }

    // ---- the beat, and natural Hearts joining the registry ----

    private static void tick(ServerLevel level) {
        int every = UnderConfig.beatTicks();
        if (level.getGameTime() % every != 0) return;
        for (BlockPos h : hearts(level)) {
            if (!level.isLoaded(h) || !level.getBlockState(h).is(ModDomain.DRAGON_HEART.get()) || !cradledCached(level, h)) continue;
            if (level.players().stream().noneMatch(p -> p.distanceToSqr(h.getCenter()) < (double) UnderConfig.beatRange() * UnderConfig.beatRange())) continue; // spectators see it beat too
            beat(level, h);
        }
    }

    private static final org.joml.Vector3f BEAT_MOTE = new org.joml.Vector3f(0.45F, 0.95F, 0.88F);

    /** One beat: the cradle's veins flare, the Heart thumps and gives off a puff of motes. */
    public static void beat(ServerLevel level, BlockPos heart) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos v = heart.offset(dx, -1, dz);
                BlockState b = level.getBlockState(v);
                if (!b.is(ModUnder.HEARTVEIN.get()) || b.getValue(HeartveinBlock.SPENT)) continue;
                level.setBlock(v, b.setValue(HeartveinBlock.BEAT, true), Block.UPDATE_CLIENTS);
                level.scheduleTick(v, b.getBlock(), UnderConfig.beatLength());
            }
        level.playSound(null, heart, ModUnder.HEART_BEAT.get(), SoundSource.BLOCKS, (float) UnderConfig.beatVolume(), 1.0F);
        level.blockEvent(heart, ModDomain.DRAGON_HEART.get(), DragonHeartBlock.BEAT_EVENT, 0); // the clients run it out through the wood (HeartPulse)
        // the beat seen: a puff of pale cyan motes off the Heart and a few pale sparks rising from its basket
        int n = UnderConfig.beatMotes();
        if (n > 0) {
            double x = heart.getX() + 0.5, y = heart.getY() + 0.5, z = heart.getZ() + 0.5;
            level.sendParticles(new net.minecraft.core.particles.DustParticleOptions(BEAT_MOTE, 1.4F), x, y, z, n, 0.55, 0.45, 0.55, 0.0);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, x, y + 0.4, z, Math.max(1, n / 5), 0.35, 0.2, 0.35, 0.02);
        }
    }

    private static void loaded(ServerLevel level, LevelChunk chunk) {
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null) return;
        int x = chunk.getPos().getMiddleBlockX(), z = chunk.getPos().getMiddleBlockZ();
        for (CaveSites.Site s : near(l, x, z, 16)) {
            BlockPos c = cradle(s);
            if ((c.getX() >> 4) != chunk.getPos().x || (c.getZ() >> 4) != chunk.getPos().z) continue;
            level.getServer().execute(() -> {
                if (level.getBlockState(c).is(ModDomain.DRAGON_HEART.get())) {
                    HeartRegistry.get(level.getServer()).add(level.dimension().location().toString(), c);
                    heartsAt = Long.MIN_VALUE / 2;
                }
            });
        }
    }

    public static void register() {
        LifeSpots.register(HeartHollows::life);
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Load e) -> {
            if (e.getLevel() instanceof ServerLevel level && level.dimension() == Level.END && e.getChunk() instanceof LevelChunk c) loaded(level, c);
        });
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel level && level.dimension() == Level.END) tick(level);
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            cradleCache.clear();
            heartsCache = List.of();
            heartsAt = Long.MIN_VALUE / 2;
        });
    }
}
