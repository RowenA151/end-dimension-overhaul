package io.github.rowena151.endoverhaul.boneshoals;

import io.github.rowena151.endoverhaul.config.KnuckleboneConfig;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModBoneShoals;
import io.github.rowena151.endoverhaul.terrain.Dragonfall;
import io.github.rowena151.endoverhaul.worldgen.DragonfallSource;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Brings Knucklebones out among a fallen dragon's bones while a player is there, up to {@code knucklebone.spawnCap} about one skeleton. */
public final class KnuckleboneSpawner {
    private KnuckleboneSpawner() {}

    public static void onLevelTick(LevelTickEvent.Post e) {
        int every = KnuckleboneConfig.spawnInterval();
        if (every <= 0 || !(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END || level.getGameTime() % every != 0) return;
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null) return;
        Set<Dragonfall.Site> done = new HashSet<>();
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || p.getY() > UnderConfig.biomeTop() + 24) continue;
            Dragonfall.Site site = DragonfallSource.at(l, p.getBlockX(), p.getBlockZ(), 24);
            if (site != null && done.add(site) && level.random.nextDouble() < KnuckleboneConfig.spawnChance()) trySpawn(level, l, site, p.blockPosition());
        }
    }

    /** One of them on the ground of {@code site}, a little way from {@code near}, if there are not enough yet. Public for tests. */
    @Nullable
    public static Knucklebone trySpawn(ServerLevel level, ClusterLattice l, Dragonfall.Site site, BlockPos near) {
        double far = site.half() + site.reach();
        AABB all = new AABB(site.x() - far, level.getMinBuildHeight(), site.z() - far, site.x() + far, 0, site.z() + far);
        if (level.getEntitiesOfClass(Knucklebone.class, all, Knucklebone::isAlive).size() >= KnuckleboneConfig.spawnCap()) return null;
        RandomSource r = level.random;
        int from = KnuckleboneConfig.spawnNear(), to = KnuckleboneConfig.spawnFar();
        for (int i = 0; i < 24; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = from + r.nextDouble() * (to - from);
            BlockPos at = floor(level, l, site, near.getX() + (int) (Math.cos(a) * d), near.getZ() + (int) (Math.sin(a) * d));
            if (at == null || level.getNearestPlayer(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, from, false) != null) continue;
            Knucklebone k = ModBoneShoals.KNUCKLEBONE.get().create(level);
            if (k == null) return null;
            k.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, r.nextFloat() * 360F, 0);
            if (!level.noCollision(k)) continue;
            k.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
            level.addFreshEntity(k);
            return k;
        }
        return null;
    }

    /** Where one could stand in column (x, z) on the fall's ground, or null; never waits for a chunk. Public for the screenshot tour. */
    @Nullable
    public static BlockPos floor(ServerLevel level, ClusterLattice l, Dragonfall.Site site, int x, int z) {
        if (site.outside(x + 0.5, z + 0.5) > 0 || level.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) return null;
        Dragonfall.Column c = DragonfallSource.column(DragonfallSource.falls(l), site, x, z);
        if (!c.rock()) return null;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(x, (int) Math.ceil(c.hi) + 3, z);
        for (int i = 0; i < 5; i++, m.move(Direction.DOWN))
            if (level.getBlockState(m).isAir() && level.getBlockState(m.below()).isFaceSturdy(level, m.below(), Direction.UP)) return m.immutable();
        return null;
    }
}
