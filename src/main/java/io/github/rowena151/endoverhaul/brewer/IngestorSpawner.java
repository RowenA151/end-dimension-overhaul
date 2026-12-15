package io.github.rowena151.endoverhaul.brewer;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModBrewer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Wild Ingestors: a few grow near the Roost of a domain that has stood unbroken for {@code brewer.ingestorWildDays},
 * where breath is thickest; just outside the Roost's ring (the dragon's own ground stays its own). Up to
 * {@code brewer.ingestorWildCap} per domain life (counted in saved data, since the far side of a Roost is often
 * unloaded; a resummon starts the count again). A wild one is kept like the Brewers: it never despawns.
 */
public final class IngestorSpawner {
    private IngestorSpawner() {}

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        if (EndOverhaulConfig.ingestorWildCap() <= 0 || level.getGameTime() % EndOverhaulConfig.ingestorInterval() != 0
                || !level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING)) return;
        for (ServerPlayer p : level.players()) if (!p.isSpectator()) trySpawnNear(level, p);
    }

    /** One wild Ingestor near the Roost of the old domain {@code p} stands in, if it has room for one. Public for tests. */
    @Nullable
    public static Ingestor trySpawnNear(ServerLevel level, ServerPlayer p) {
        Cluster c = Domains.activeAt(level, p.getX(), p.getZ());
        if (c == null) return null;
        DomainRegistry.Entry entry = DomainRegistry.get(level.getServer()).peek(c.cell());
        long now = level.getGameTime();
        // A domain first seen active has stood since the world began; a resummoned one since its resummon.
        long age = entry == null || entry.stateSince() == entry.firstSeen() ? now : now - entry.stateSince();
        if (age < EndOverhaulConfig.ingestorWildDays() * 24000L) return null;
        int scale = EndLattice.get(level.getServer()).settings().endScale();
        int[] perch = DragonArena.perch(c, scale, EndOverhaulConfig.perchOffset());
        int roost = EndOverhaulConfig.roostRadius(), reach = roost + 96;
        if (Mth.lengthSquared(p.getX() - perch[0], p.getZ() - perch[1]) > (double) reach * reach) return null;
        long cell = ((long) c.cell().i() << 32) | (c.cell().j() & 0xFFFFFFFFL), since = entry == null ? 0 : entry.stateSince();
        Wild wild = wild(level);
        if (wild.count(cell, since) >= EndOverhaulConfig.ingestorWildCap()) return null;
        RandomSource r = level.random;
        double angle = r.nextDouble() * Math.PI * 2, dist = roost + 8 + r.nextDouble() * 40;
        int x = Mth.floor(perch[0] + Math.cos(angle) * dist), z = Mth.floor(perch[1] + Math.sin(angle) * dist);
        if (!level.isPositionEntityTicking(new BlockPos(x, 0, z)) || !Domains.isActive(level, x, z)) return null;
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (ground <= Math.max(level.getMinBuildHeight(), 0) + 1) return null;
        BlockPos at = new BlockPos(x, ground, z);
        // Ground under all of it, not half over the edge of an island.
        for (int dx = -1; dx <= 1; dx += 2)
            for (int dz = -1; dz <= 1; dz += 2) {
                BlockPos under = new BlockPos(x + dx, ground - 1, z + dz);
                if (!level.getFluidState(under).isEmpty() || !level.getBlockState(under).isFaceSturdy(level, under, net.minecraft.core.Direction.UP)) return null;
            }
        if (!level.getFluidState(at.below()).isEmpty() || !level.getBlockState(at.below()).isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP)) return null;
        Ingestor i = ModBrewer.INGESTOR.get().create(level);
        if (i == null) return null;
        i.moveTo(x + 0.5, ground, z + 0.5, r.nextFloat() * 360, 0);
        if (!level.noCollision(i) || !net.neoforged.neoforge.event.EventHooks.checkSpawnPosition(i, level, MobSpawnType.NATURAL)) return null;
        net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(i, level, level.getCurrentDifficultyAt(at), MobSpawnType.NATURAL, null);
        if (i.isSpawnCancelled()) return null;
        i.setPersistenceRequired();
        if (!level.addFreshEntity(i)) return null;
        wild.add(cell, since);
        return i;
    }

    public static Wild wild(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(new net.minecraft.world.level.saveddata.SavedData.Factory<>(Wild::new, Wild::load, null), Wild.NAME);
    }

    /** Wild Ingestors placed near each domain's Roost since it last came alive. */
    public static final class Wild extends net.minecraft.world.level.saveddata.SavedData {
        static final String NAME = "endoverhaul_wild_ingestors";
        private record Count(long since, int n) {}
        private final java.util.Map<Long, Count> counts = new java.util.HashMap<>();

        public int count(long cell, long since) {
            Count c = counts.get(cell);
            return c == null || c.since() != since ? 0 : c.n();
        }

        void add(long cell, long since) {
            counts.put(cell, new Count(since, count(cell, since) + 1));
            setDirty();
        }

        static Wild load(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider p) {
            Wild w = new Wild();
            for (var t : tag.getList("cells", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
                var c = (net.minecraft.nbt.CompoundTag) t;
                w.counts.put(c.getLong("cell"), new Count(c.getLong("since"), c.getInt("n")));
            }
            return w;
        }

        @Override
        public net.minecraft.nbt.CompoundTag save(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider p) {
            var list = new net.minecraft.nbt.ListTag();
            counts.forEach((cell, c) -> {
                var t = new net.minecraft.nbt.CompoundTag();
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
