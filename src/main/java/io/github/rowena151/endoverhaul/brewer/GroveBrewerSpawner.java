package io.github.rowena151.endoverhaul.brewer;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModBrewer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Wild End Brewers (T13a): besides the cities' ones, a few live loose in the Chorus Grove, feral (they run from a player
 * until a Chorus Fruit or a lead calms them, as a Decaying City's do). Very rarely the one placed is an Ingestor. Unlike
 * the cities' ones a wild one despawns when no one is near, until a player calms, leads, names or feeds it; then it is
 * kept like every Brewer. The cap counts every Brewer near the player, wild or kept.
 */
public final class GroveBrewerSpawner {
    private GroveBrewerSpawner() {}

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END || !EndOverhaulConfig.groveBrewers()) return;
        if (level.getGameTime() % EndOverhaulConfig.groveBrewerInterval() != 0
                || !level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING)) return;
        for (ServerPlayer p : level.players())
            if (!p.isSpectator() && level.random.nextDouble() < EndOverhaulConfig.groveBrewerChance()) trySpawnNear(level, p, level.random);
    }

    /** One wild Brewer (or, rarely, an Ingestor) on Chorus Grove ground near {@code p}, under the cap. Public for tests. */
    @Nullable
    public static EndBrewer trySpawnNear(ServerLevel level, ServerPlayer p, RandomSource r) {
        int range = EndOverhaulConfig.groveBrewerRange();
        if (level.getEntitiesOfClass(EndBrewer.class, new AABB(p.blockPosition()).inflate(range, 64, range)).size() >= EndOverhaulConfig.groveBrewerCap()) return null;
        double angle = r.nextDouble() * Math.PI * 2, dist = range / 3.0 + r.nextDouble() * range * 2 / 3.0;
        int x = Mth.floor(p.getX() + Math.cos(angle) * dist), z = Mth.floor(p.getZ() + Math.sin(angle) * dist);
        if (!level.isPositionEntityTicking(new BlockPos(x, 0, z))) return null;
        int ground = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (ground <= Math.max(level.getMinBuildHeight(), 0) + 1) return null; // over the void or the tears
        BlockPos at = new BlockPos(x, ground, z);
        if (!level.getBiome(at).is(io.github.rowena151.endoverhaul.pond.TearFrog.CHORUS_GROVE)) return null;
        // A quiet Grove keeps only a share of its wild Brewers (V1-D: spawns read the live life value).
        if (r.nextDouble() >= io.github.rowena151.endoverhaul.lattice.DomainLife.spawnShare(
                io.github.rowena151.endoverhaul.domain.Domains.life(level, x + 0.5, z + 0.5), EndOverhaulConfig.quietGroveSpawnShare())) return null;
        BlockPos under = at.below();
        if (!level.getFluidState(under).isEmpty() || !level.getBlockState(under).isFaceSturdy(level, under, Direction.UP)) return null;
        boolean ingestor = r.nextDouble() < EndOverhaulConfig.groveIngestorChance();
        EndBrewer b = (ingestor ? ModBrewer.INGESTOR.get() : ModBrewer.END_BREWER.get()).create(level);
        if (b == null) return null;
        b.moveTo(x + 0.5, ground, z + 0.5, r.nextFloat() * 360.0F, 0.0F);
        if (!level.noCollision(b) || !net.neoforged.neoforge.event.EventHooks.checkSpawnPosition(b, level, MobSpawnType.NATURAL)) return null;
        net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(b, level, level.getCurrentDifficultyAt(at), MobSpawnType.NATURAL, null);
        if (b.isSpawnCancelled()) return null;
        if (!ingestor) {
            b.makeWild(b.getRandom());
            Overfull.maybeWild(b, r);
        }
        b.setGroveWild(true); // despawns like any wild creature until a player calms, leads, names or feeds it
        return level.addFreshEntity(b) ? b : null;
    }
}
