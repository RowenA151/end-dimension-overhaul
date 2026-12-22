package io.github.rowena151.endoverhaul.waterkin;

import io.github.rowena151.endoverhaul.config.HangingWatersConfig;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.config.WaterKinConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModWaterKin;
import io.github.rowena151.endoverhaul.terrain.HangingWaters;
import io.github.rowena151.endoverhaul.worldgen.HangingWatersSource;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Brings the water kin into the Hanging Waters near players, each where it likes to be: rays by the rock, wisps in the deep, lances in the tendrils. */
public final class WaterKinSpawner {
    private WaterKinSpawner() {}

    /** One of the kinds: how many near a player, and how many together. */
    public record Kind(EntityType<? extends WaterKin> type, int cap, int group) {}

    public static List<Kind> kinds() {
        return List.of(new Kind(ModWaterKin.TIDERAY.get(), WaterKinConfig.tiderayCap(), WaterKinConfig.tiderayGroupMax()),
                new Kind(ModWaterKin.BELLFISH.get(), WaterKinConfig.bellfishCap(), WaterKinConfig.bellfishGroupMax()),
                new Kind(ModWaterKin.DEEPWISP.get(), WaterKinConfig.deepwispCap(), WaterKinConfig.deepwispGroupMax()),
                new Kind(ModWaterKin.REEDLANCE.get(), WaterKinConfig.reedlanceCap(), WaterKinConfig.reedlanceGroupMax()));
    }

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        if (level.getGameTime() % 20 == 0) WaterKin.sweep();
        if (level.getGameTime() % WaterKinConfig.interval() != 0 || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        var kinds = kinds();
        for (ServerPlayer p : level.players())
            if (!p.isSpectator() && p.getY() < UnderConfig.biomeTop() + 16) trySpawnNear(level, p.blockPosition(), kinds.get(level.random.nextInt(kinds.size())), true);
    }

    /** One attempt to bring a group of {@code kind} near {@code near}; returns what spawned. {@code tickingOnly} false: loaded chunks will do (tests). */
    public static List<WaterKin> trySpawnNear(ServerLevel level, BlockPos near, Kind kind, boolean tickingOnly) {
        List<WaterKin> out = new ArrayList<>();
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null || !HangingWatersConfig.waters().enabled() || kind.cap <= 0) return out;
        int range = WaterKinConfig.range();
        int have = level.getEntities(kind.type, new AABB(near).inflate(range + 16, 64, range + 16), x -> true).size();
        RandomSource r = level.random;
        for (int t = 0; t < WaterKinConfig.tries() && have < kind.cap; t++) {
            double a = r.nextDouble() * Math.PI * 2, d = range * (0.35 + 0.65 * r.nextDouble());
            int x = Mth.floor(near.getX() + Math.cos(a) * d), z = Mth.floor(near.getZ() + Math.sin(a) * d);
            if (tickingOnly ? !level.isPositionEntityTicking(new BlockPos(x, 0, z)) : !level.hasChunkAt(new BlockPos(x, 0, z))) continue;
            HangingWaters.Column c = HangingWatersSource.column(l, x, z);
            boolean high = c.upperDepth >= 4 && (c.depth < 4 || r.nextBoolean());
            int lo = high ? c.upperBottom : c.bottom, hi = high ? c.upperTop : c.top;
            int room = kind.type == ModWaterKin.DEEPWISP.get() ? 6 : 4;
            if (hi - lo < room) continue;
            BlockPos at = new BlockPos(x, lo + 1 + r.nextInt(hi - lo - 3), z);
            // well inside the distance they despawn past, and out of the player's face
            if (at.distSqr(near) > 100 * 100 || at.distSqr(near) < 16 * 16 || !open(level, at)) continue;
            int n = Math.min(kind.cap - have, 1 + r.nextInt(kind.group));
            for (int i = 0; i < n; i++) {
                BlockPos p = i == 0 ? at : at.offset(r.nextInt(7) - 3, r.nextInt(3) - 1, r.nextInt(7) - 3);
                if (!open(level, p)) continue;
                WaterKin k = kind.type.create(level);
                if (k == null) return out;
                k.moveTo(p.getX() + 0.5, p.getY() + 0.1, p.getZ() + 0.5, r.nextFloat() * 360F, 0F);
                if (!level.noCollision(k) || !EventHooks.checkSpawnPosition(k, level, MobSpawnType.NATURAL)) continue;
                EventHooks.finalizeMobSpawn(k, level, level.getCurrentDifficultyAt(p), MobSpawnType.NATURAL, null);
                if (k.isSpawnCancelled()) continue;
                level.addFreshEntity(k);
                out.add(k);
            }
            return out;
        }
        return out;
    }

    private static boolean open(ServerLevel level, BlockPos at) {
        if (!WaterKin.wet(level, at)) return false;
        for (var d : net.minecraft.core.Direction.values()) if (!WaterKin.wet(level, at.relative(d))) return false;
        return true;
    }
}
