package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.Destabilisation;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * The First colonise a dead domain (docs/07, bestiary sphere 1): they keep out of a living one, but some days after its
 * dragon dies they begin to come in, a few at first and more as the days pass, greening its stone with sculk as they
 * walk. If the dragon is resummoned, those caught inside become Aberrant Endermen (see ClusterFights.tryResummon).
 * Arrivals are counted per domain and per death, so wandering a big domain never grows it past {@code colonyDomainCap}.
 */
public final class Colonies {
    private Colonies() {}

    /** Marks a First that came in as a colonist (it keeps no well). */
    public static final String COLONIST = "endoverhaul_colonist";
    /** Spots tried per arrival. */
    private static final int TRIES = 12;

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel end) || end.dimension() != Level.END) return;
        if (end.getGameTime() % EndOverhaulConfig.colonyInterval() != 0 || EndOverhaulConfig.colonyChance() <= 0) return;
        for (ServerPlayer p : end.players()) {
            if (p.isSpectator()) continue;
            if (end.random.nextDouble() < EndOverhaulConfig.colonyChance()) tryArrive(end, p.blockPosition(), end.getGameTime(), true);
        }
    }

    /**
     * One colonist arrives near {@code near} if it lies in a domain dead long enough and both the domain and the spot
     * have room for one. {@code tickingOnly}: only where entities tick (false for tests on merely loaded chunks).
     */
    @Nullable
    public static TheFirst tryArrive(ServerLevel end, BlockPos near, long now, boolean tickingOnly) {
        DomainRegistry.Entry dead = Destabilisation.deadDomain(end, near.getX(), near.getZ());
        if (dead == null) return null;
        long ticksDead = now - dead.stateSince();
        int days = EndOverhaulConfig.colonyDays();
        long cell = cellAt(end, near);
        Arrivals arrivals = arrivals(end);
        if (arrivals.count(cell, dead.stateSince()) >= ColonyRule.allowed(ticksDead, days, EndOverhaulConfig.colonyDomainCap())) return null;
        int r = EndOverhaulConfig.colonyRadius();
        AABB box = new AABB(near.getX() - r, end.getMinBuildHeight(), near.getZ() - r, near.getX() + r + 1, end.getMaxBuildHeight(), near.getZ() + r + 1);
        int here = end.getEntitiesOfClass(TheFirst.class, box, f -> f.getPersistentData().getBoolean(COLONIST)).size();
        if (here >= ColonyRule.allowed(ticksDead, days, EndOverhaulConfig.colonyCap())) return null;
        double minD = EndOverhaulConfig.colonyMinDistance();
        for (int i = 0; i < TRIES; i++) {
            int x = near.getX() + end.random.nextInt(2 * r + 1) - r, z = near.getZ() + end.random.nextInt(2 * r + 1) - r;
            if (!end.hasChunk(x >> 4, z >> 4)) continue;
            int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos at = new BlockPos(x, y, z);
            if (tickingOnly && !end.isPositionEntityTicking(at)) continue;
            if (Destabilisation.deadDomain(end, x, z) == null || Destabilisation.inHeartZone(end, Vec3.atBottomCenterOf(at))) continue;
            if (end.getNearestPlayer(x + 0.5, y, z + 0.5, minD, false) != null) continue; // out of the way, not at your elbow
            var ground = end.getBlockState(at.below());
            if (y <= end.getMinBuildHeight() + 1 || !(ground.is(io.github.rowena151.endoverhaul.registry.ModGround.END_GROUND) || ground.is(Blocks.SCULK))) continue;
            TheFirst f = ModFirst.THE_FIRST.get().create(end);
            if (f == null) return null;
            f.moveTo(x + 0.5, y, z + 0.5, end.random.nextFloat() * 360F, 0);
            if (!end.noCollision(f)) continue;
            net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(f, end, end.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
            f.getPersistentData().putBoolean(COLONIST, true);
            f.restrictTo(at, EndOverhaulConfig.firstWellRadius()); // settles where it came in
            end.addFreshEntity(f);
            arrivals.add(cell, dead.stateSince());
            return f;
        }
        return null;
    }

    /**
     * The key arrivals are counted under: the dead domain's own (a wild nest's apart from its cluster's, so the two
     * never reset each other's count), by the same rule {@link Destabilisation#deadDomain} found it with.
     */
    private static long cellAt(ServerLevel end, BlockPos p) {
        var d = io.github.rowena151.endoverhaul.domain.Domains.at(end, p.getX(), p.getZ());
        if (d != null) return d.key();
        var l = EndLattice.get(end.getServer());
        int s = l.settings().endScale();
        var c = EndZones.domainCluster(l, p.getX() / (double) s, p.getZ() / (double) s).cell();
        return ((long) c.i() << 32) | (c.j() & 0xFFFFFFFFL);
    }

    public static Arrivals arrivals(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Arrivals::new, Arrivals::load, null), Arrivals.NAME);
    }

    /** Colonists that have arrived in each dead domain since it last died (a resummon and a new death start again). */
    public static final class Arrivals extends SavedData {
        static final String NAME = "endoverhaul_colonies";
        private record Count(long since, int n) {}
        private final Map<Long, Count> counts = new HashMap<>();

        public int count(long cell, long since) {
            Count c = counts.get(cell);
            return c == null || c.since() != since ? 0 : c.n();
        }

        void add(long cell, long since) {
            counts.put(cell, new Count(since, count(cell, since) + 1));
            setDirty();
        }

        static Arrivals load(CompoundTag tag, HolderLookup.Provider p) {
            Arrivals a = new Arrivals();
            for (Tag t : tag.getList("cells", Tag.TAG_COMPOUND)) {
                CompoundTag c = (CompoundTag) t;
                a.counts.put(c.getLong("cell"), new Count(c.getLong("since"), c.getInt("n")));
            }
            return a;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider p) {
            ListTag list = new ListTag();
            counts.forEach((cell, c) -> {
                CompoundTag t = new CompoundTag();
                t.putLong("cell", cell);
                t.putLong("since", c.since());
                t.putInt("n", c.n());
                list.add(t);
            });
            tag.put("cells", list);
            return tag;
        }
    }
}
