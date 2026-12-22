package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModVaulters;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Natural Vaulter spawns: small herds on the tops of the outer islands' standard Chorus Grove, near players, up to a
 * cap. Never in the Enhanced Grove on the Eyrie's own island (T13), nor over the void-tear ocean.
 */
public final class VaulterSpawner {
    private VaulterSpawner() {}

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        int interval = EndOverhaulConfig.vaulterSpawnInterval();
        if (interval <= 0 || level.getGameTime() % interval != 0 || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        for (ServerPlayer p : level.players()) if (!p.isSpectator()) trySpawnNear(level, p);
    }

    /** Whether a Vaulter may live at End block column (x, z): the standard Chorus Grove, outside the Enhanced Grove. */
    public static boolean habitat(ServerLevel level, int x, int y, int z) {
        if (!level.getBiome(new BlockPos(x, y, z)).is(io.github.rowena151.endoverhaul.pond.TearFrog.CHORUS_GROVE)) return false;
        // A quiet Grove (its dragon slain) keeps only a share of its herds (V1-D: spawns read the live life value).
        if (level.random.nextDouble() >= io.github.rowena151.endoverhaul.lattice.DomainLife.spawnShare(
                io.github.rowena151.endoverhaul.domain.Domains.life(level, x + 0.5, z + 0.5), EndOverhaulConfig.quietGroveSpawnShare())) return false;
        return io.github.rowena151.endoverhaul.worldgen.EyrieGen.groveFactor(level.getSeed(), x, z, 2.0) <= 1.0;
    }

    /** One herd near {@code p}, if there is room under the cap; returns those spawned. Public for tests. */
    public static List<Vaulter> trySpawnNear(ServerLevel level, ServerPlayer p) {
        List<Vaulter> out = new ArrayList<>();
        int range = EndOverhaulConfig.vaulterSpawnRange(), cap = EndOverhaulConfig.vaulterSpawnCap();
        AABB box = new AABB(p.getX() - range, level.getMinBuildHeight(), p.getZ() - range, p.getX() + range, level.getMaxBuildHeight(), p.getZ() + range);
        int near = level.getEntitiesOfClass(Vaulter.class, box, v -> !v.isTame()).size();
        if (near >= cap) return out;
        RandomSource r = level.random;
        // Out of sight of the player where the range allows, always inside the box the cap counts.
        double near0 = Math.min(24, range / 2.0);
        double angle = r.nextDouble() * Math.PI * 2, dist = near0 + r.nextDouble() * Math.max(1, range - 4 - near0);
        int x = Mth.floor(p.getX() + Math.cos(angle) * dist), z = Mth.floor(p.getZ() + Math.sin(angle) * dist);
        if (!level.isPositionEntityTicking(new BlockPos(x, 0, z))) return out;
        int ground = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (ground <= Math.max(level.getMinBuildHeight(), 0) + 1 || !habitat(level, x, ground, z)) return out;
        int min = EndOverhaulConfig.vaulterHerdMin(), max = EndOverhaulConfig.vaulterHerdMax();
        int herd = Math.min(cap - near, min + r.nextInt(max - min + 1));
        for (int i = 0; i < herd; i++) {
            int mx = x + r.nextInt(9) - 4, mz = z + r.nextInt(9) - 4;
            BlockPos column = new BlockPos(mx, 0, mz);
            if (!level.isPositionEntityTicking(column)) continue;
            int own = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, mx, mz);
            BlockPos below = new BlockPos(mx, own - 1, mz);
            if (own <= Math.max(level.getMinBuildHeight(), 0) + 1 || !level.getFluidState(below).isEmpty()
                    || !level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) continue;
            Vaulter v = ModVaulters.VAULTER.get().create(level);
            if (v == null) break;
            v.moveTo(mx + 0.5, own, mz + 0.5, r.nextFloat() * 360.0F, 0.0F);
            if (!level.noCollision(v) || !net.neoforged.neoforge.event.EventHooks.checkSpawnPosition(v, level, MobSpawnType.NATURAL)) continue;
            net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(v, level, level.getCurrentDifficultyAt(v.blockPosition()), MobSpawnType.NATURAL, null);
            if (v.isSpawnCancelled()) continue;
            if (level.addFreshEntity(v)) out.add(v);
        }
        return out;
    }
}
