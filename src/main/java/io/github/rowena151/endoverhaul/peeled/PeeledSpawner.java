package io.github.rowena151.endoverhaul.peeled;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.hollow.HollowSpawner;
import io.github.rowena151.endoverhaul.mote.BottledVoidMoteItem;
import io.github.rowena151.endoverhaul.registry.ModPeeled;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** The Peeled are found alone, deep in the Wastes, far from domains and villages. */
public final class PeeledSpawner {
    private PeeledSpawner() {}

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        if (level.getGameTime() % Math.max(1, EndOverhaulConfig.peeledInterval()) != 0) return;
        for (ServerPlayer p : level.players())
            if (!p.isSpectator() && level.random.nextDouble() < EndOverhaulConfig.peeledChance()) {
                float a = level.random.nextFloat() * Mth.TWO_PI;
                int d = 24 + level.random.nextInt(25);
                trySpawnAt(level, (int) (p.getX() + Mth.cos(a) * d), (int) (p.getZ() + Mth.sin(a) * d), true);
            }
    }

    /** A Peeled standing on the ground at column x, z, if the habitat rules allow it; null if not. Public for tests. */
    @Nullable
    public static Peeled trySpawnAt(ServerLevel level, int x, int z, boolean tickingOnly) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (y <= Math.max(level.getMinBuildHeight(), 0) + 1) return null; // no ground: the void or the void-tear ocean
        BlockPos at = new BlockPos(x, y, z);
        if (tickingOnly ? !level.isPositionEntityTicking(at) : !level.isLoaded(at)) return null;
        if (!level.getBiome(at).is(HollowSpawner.END_WASTES) || !level.getFluidState(at.below()).isEmpty()) return null;
        if (io.github.rowena151.endoverhaul.domain.Domains.isActive(level, x, z)) return null;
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
}
