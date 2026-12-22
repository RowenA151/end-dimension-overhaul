package io.github.rowena151.endoverhaul.life;

import io.github.rowena151.endoverhaul.chorus.GroveWither;
import io.github.rowena151.endoverhaul.config.FenConfig;
import io.github.rowena151.endoverhaul.config.GroveConfig;
import io.github.rowena151.endoverhaul.config.LifeCatchupConfig;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.domain.Destabilisation;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.fen.FenLife;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.Domain;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

/**
 * Where life catch-up reads the world: the live look at a spot, the look world gen laid down there, the biome flags the
 * rules ask, and a chunk's life key. {@link #END} is the real one; game tests hand in their own for a patch of the
 * superflat Overworld (which has no dragons' life).
 */
public interface LifeEnv extends LifeRules.Where {
    /** Whether catch-up works the column at block (x, z) (a test patch's bounds; everywhere for the End). */
    boolean covers(int x, int z);

    /** The live look at {@code pos} (a column's surface). */
    int look(ServerLevel level, BlockPos pos, LifeLook.Thresholds t);

    /** The live life at {@code pos}, 0..1 (for the admin command and the stored info). */
    double life(ServerLevel level, BlockPos pos);

    /** The look world gen laid down at block (x, z): the seeded life, every dragon alive. */
    int genLook(ServerLevel level, int x, int z, LifeLook.Thresholds t);

    /** A hash of everything the life over {@code pos} hangs on now; a chunk whose key changed checks its life again. */
    long key(ServerLevel level, ChunkPos pos);

    /** Whether this is the End (Breath Moss outside a fen follows life only there). */
    boolean end();

    /** Where a change of life here comes from, for the front it crosses the land in; null: none, the change is scattered. */
    default LifeFront front(ServerLevel level, BlockPos at) {
        return null;
    }

    /** Minutes a whole chunk's catch-up takes: a new chunk's, a dying one's, a reviving one's (config; tests go faster). */
    default double minutes(boolean fresh, boolean dying) {
        return fresh ? LifeCatchupConfig.newChunkMinutes() : dying ? LifeCatchupConfig.dieMinutes() : LifeCatchupConfig.reviveMinutes();
    }

    /** The thresholds the config gives. */
    static LifeLook.Thresholds thresholds() {
        return new LifeLook.Thresholds(FenConfig.deadLife(), FenConfig.aliveLife(), GroveConfig.witherLife(),
                Math.max(GroveConfig.witherLife(), LifeCatchupConfig.groveReviveLife()), UnderConfig.aliveLife(), FenConfig.aliveGenLife(),
                io.github.rowena151.endoverhaul.config.EndOverhaulConfig.mushroomGlowLife());
    }

    static long mix(long h, long v) {
        return CatchupPace.mix(h * 31 + v);
    }

    /** The End: the dragons' live life, the life spots and placed Hearts. */
    LifeEnv END = new LifeEnv() {
        @Override
        public boolean covers(int x, int z) {
            return true;
        }

        @Override
        public boolean inFen(BlockPos pos) {
            return false; // asked through the level: see the overload use in LifeCatchup
        }

        @Override
        public boolean inGrove(BlockPos pos) {
            return false;
        }

        @Override
        public int look(ServerLevel level, BlockPos pos, LifeLook.Thresholds t) {
            double x = pos.getX() + 0.5, z = pos.getZ() + 0.5;
            double dragons = Domains.life(level, x, z);
            boolean heart = Destabilisation.inHeartZone(level, Vec3.atCenterOf(pos));
            double life = heart && FenConfig.heartLife() > 0 ? Math.max(dragons, FenConfig.heartLife()) : dragons;
            return LifeLook.look(life, heart || Domains.isActive(level, x, z), dragons, t);
        }

        @Override
        public double life(ServerLevel level, BlockPos pos) {
            return FenLife.life(level, pos);
        }

        @Override
        public int genLook(ServerLevel level, int x, int z, LifeLook.Thresholds t) {
            ClusterLattice l = EndLattice.get(level.getServer());
            return LifeLook.genLook(EndBiomes.potential(l, x + 0.5, z + 0.5), Domains.at(level, x + 0.5, z + 0.5) != null, t);
        }

        @Override
        public long key(ServerLevel level, ChunkPos pos) {
            ClusterLattice l = EndLattice.get(level.getServer());
            int e = l.settings().endScale();
            DomainRegistry reg = DomainRegistry.get(level.getServer());
            long now = level.getGameTime();
            double step = LifeCatchupConfig.strengthStep();
            long h = mix(LifeEpoch.get(), now / Math.max(1, LifeCatchupConfig.spotRecheckTicks()));
            double x = pos.getMiddleBlockX() / (double) e, z = pos.getMiddleBlockZ() / (double) e;
            for (Domain d : Domains.around(l, x, z)) {
                DomainRegistry.Entry entry = reg.peek(d);
                h = mix(h, d.key());
                if (entry == null) continue;
                h = mix(h, entry.state().ordinal());
                h = mix(h, entry.stateSince());
                h = mix(h, Math.round(Domains.strength(entry, now) / step));
            }
            return h;
        }

        @Override
        public LifeFront front(ServerLevel level, BlockPos at) {
            BlockPos heart = Destabilisation.heartOver(level, Vec3.atCenterOf(at));
            if (heart != null) return new LifeFront(heart.getX() + 0.5, heart.getZ() + 0.5, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.heartRadius());
            ClusterLattice l = EndLattice.get(level.getServer());
            double e = l.settings().endScale(), x = at.getX() / e, z = at.getZ() / e;
            Domain d = Domains.nearestEdge(l, x, z);
            // Past a domain's reach (a clutch or Heart Hollow out in the Wastes) no dragon is the cause.
            if (d == null || d.distance(x, z) > d.radius() * io.github.rowena151.endoverhaul.config.EndOverhaulConfig.lifeShape().cutoff() + 16 / e) return null;
            return new LifeFront(d.centerX() * e, d.centerZ() * e, d.radius() * e * io.github.rowena151.endoverhaul.config.EndOverhaulConfig.lifeShape().cutoff());
        }

        @Override
        public boolean end() {
            return true;
        }
    };

    /** The biome flags for the End, read off the level (the chunk's own quart biome, no fuzzy zoom). */
    static LifeRules.Where where(ServerLevel level, LifeEnv env) {
        if (env != END) return env;
        return new LifeRules.Where() {
            @Override
            public boolean inFen(BlockPos pos) {
                return FenLife.inFen(level, pos);
            }

            @Override
            public boolean inGrove(BlockPos pos) {
                return level.getNoiseBiome(pos.getX() >> 2, pos.getY() >> 2, pos.getZ() >> 2).is(GroveWither.GROVE);
            }
        };
    }
}
