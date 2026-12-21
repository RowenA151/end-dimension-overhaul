package io.github.rowena151.endoverhaul.peeled;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.hollow.HollowSpawner;
import io.github.rowena151.endoverhaul.mote.BottledVoidMoteItem;
import io.github.rowena151.endoverhaul.registry.ModPeeled;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * The Peeled are found alone, deep in the Wastes, far from villages; rarely inside a dragon's domain; and, very rarely,
 * one wanders the Overworld in an Enderman's place.
 */
public final class PeeledSpawner {
    private PeeledSpawner() {}

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        if (level.getGameTime() % Math.max(1, EndOverhaulConfig.peeledInterval()) != 0) return;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator()) continue;
            float a = level.random.nextFloat() * Mth.TWO_PI;
            int d = 24 + level.random.nextInt(25);
            int x = (int) (p.getX() + Mth.cos(a) * d), z = (int) (p.getZ() + Mth.sin(a) * d);
            // Deep in the Wastes they are common enough to meet; inside a domain, a rare sight.
            double chance = Domains.isActive(level, x, z) ? EndOverhaulConfig.peeledDomainChance() : EndOverhaulConfig.peeledChance();
            if (io.github.rowena151.endoverhaul.structure.QuarryGuard.near(level, x, z)) chance *= io.github.rowena151.endoverhaul.config.QuarryConfig.peeledFactor(); // the Peeled hold the First's quarries
            if (level.random.nextDouble() < chance) trySpawnAt(level, x, z, true, true);
        }
    }

    /** As {@link #trySpawnAt(ServerLevel, int, int, boolean, boolean)}, Wastes only (never inside a domain). */
    @Nullable
    public static Peeled trySpawnAt(ServerLevel level, int x, int z, boolean tickingOnly) {
        return trySpawnAt(level, x, z, tickingOnly, false);
    }

    /**
     * A Peeled standing on the ground at column x, z, if the habitat rules allow it; null if not. Outside domains it
     * needs the Wastes; inside an active domain (only when {@code domains}) any ground will do. Public for tests.
     */
    @Nullable
    public static Peeled trySpawnAt(ServerLevel level, int x, int z, boolean tickingOnly, boolean domains) {
        int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (y <= Math.max(level.getMinBuildHeight(), 0) + 1) return null; // no ground: the void or the void-tear ocean
        BlockPos at = new BlockPos(x, y, z);
        if (tickingOnly ? !level.isPositionEntityTicking(at) : !level.isLoaded(at)) return null;
        if (!level.getFluidState(at.below()).isEmpty()) return null;
        if (Domains.isActive(level, x, z)) {
            if (!domains) return null;
        } else if (!HollowSpawner.wastes(level.getBiome(at))) return null;
        if (BottledVoidMoteItem.nearestWell(level, at, EndOverhaulConfig.peeledWellDistance()).isPresent()) return null;
        if (!level.getEntitiesOfClass(Peeled.class, new AABB(at).inflate(EndOverhaulConfig.peeledAloneRadius())).isEmpty()) return null;
        Peeled p = ModPeeled.PEELED.get().create(level);
        if (p == null) return null;
        p.moveTo(x + 0.5, y, z + 0.5, level.random.nextFloat() * 360F, 0);
        if (!level.noCollision(p) || !net.neoforged.neoforge.event.EventHooks.checkSpawnPosition(p, level, MobSpawnType.NATURAL)) return null;
        net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(p, level, level.getCurrentDifficultyAt(at), MobSpawnType.NATURAL, null);
        if (p.isSpawnCancelled()) return null;
        return level.addFreshEntity(p) ? p : null;
    }

    /** A natural Overworld Enderman spawn is, now and then, a Peeled that has wandered out of the End instead. */
    public static void onFinalizeSpawn(FinalizeSpawnEvent e) {
        if (e.getEntity().getType() != EntityType.ENDERMAN || e.getSpawnType() != MobSpawnType.NATURAL || e.isSpawnCancelled()) return;
        if (!(e.getLevel() instanceof ServerLevel level)) return; // never from a world-gen region off the main thread
        if (level.dimension() != Level.OVERWORLD || level.random.nextDouble() >= EndOverhaulConfig.peeledOverworldChance()) return;
        if (replace(level, e.getX(), e.getY(), e.getZ(), e.getEntity().getYRot()) != null) e.setSpawnCancelled(true);
    }

    /** A Peeled in place of an Enderman about to spawn at x, y, z; null if it could not stand there. Public for tests. */
    @Nullable
    public static Peeled replace(ServerLevel level, double x, double y, double z, float yRot) {
        Peeled p = ModPeeled.PEELED.get().create(level);
        if (p == null) return null;
        p.moveTo(x, y, z, yRot, 0);
        if (!level.noCollision(p)) return null;
        BlockPos at = p.blockPosition();
        net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(p, level, level.getCurrentDifficultyAt(at), MobSpawnType.NATURAL, null);
        if (p.isSpawnCancelled()) return null;
        return level.addFreshEntity(p) ? p : null;
    }
}
