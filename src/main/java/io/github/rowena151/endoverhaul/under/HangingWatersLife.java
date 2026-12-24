package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.config.HangingWatersConfig;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.terrain.HangingWaters;
import io.github.rowena151.endoverhaul.worldgen.HangingWatersSource;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.animal.TropicalFish;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Life in the Hanging Waters: shoals of Tropical Fish in the End's own colours and Glow Squid, kept up near players by their
 * own spawner (vanilla's looks for water by the world's sea level). They also turn back at the water's edge: vanilla's swim
 * straight on, and here that means out into the void.
 */
public final class HangingWatersLife {
    private HangingWatersLife() {}

    private static final DyeColor[] BODY = {DyeColor.CYAN, DyeColor.LIGHT_BLUE, DyeColor.PURPLE, DyeColor.BLACK, DyeColor.BLUE},
            MARKS = {DyeColor.WHITE, DyeColor.CYAN, DyeColor.LIGHT_BLUE, DyeColor.MAGENTA};

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        if (level.getGameTime() % HangingWatersConfig.lifeInterval() != 0 || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        for (ServerPlayer p : level.players())
            if (!p.isSpectator() && p.getY() < UnderConfig.biomeTop() + 16) trySpawnNear(level, p.blockPosition(), level.random.nextInt(3) == 0, true);
    }

    /** One attempt near {@code near}, for Glow Squid or fish; returns what spawned. {@code tickingOnly} false: loaded chunks will do (tests). */
    public static List<WaterAnimal> trySpawnNear(ServerLevel level, BlockPos near, boolean squid, boolean tickingOnly) {
        List<WaterAnimal> out = new ArrayList<>();
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null || !HangingWatersConfig.waters().enabled()) return out;
        EntityType<? extends WaterAnimal> type = squid ? EntityType.GLOW_SQUID : EntityType.TROPICAL_FISH;
        int range = HangingWatersConfig.lifeRange(), cap = squid ? HangingWatersConfig.glowSquidCap() : HangingWatersConfig.fishCap();
        int have = level.getEntities(type, new AABB(near).inflate(range + 16, 64, range + 16), x -> true).size();
        RandomSource r = level.random;
        // well inside the distance they despawn past, up and down too
        double most = type.getCategory().getDespawnDistance() - 8;
        for (int t = 0; t < HangingWatersConfig.lifeTries() && have < cap; t++) {
            double a = r.nextDouble() * Math.PI * 2, d = range * (0.35 + 0.65 * r.nextDouble());
            int x = Mth.floor(near.getX() + Math.cos(a) * d), z = Mth.floor(near.getZ() + Math.sin(a) * d);
            if (tickingOnly ? !level.isPositionEntityTicking(new BlockPos(x, 0, z)) : !level.hasChunkAt(new BlockPos(x, 0, z))) continue;
            HangingWaters.Column c = HangingWatersSource.column(l, x, z);
            boolean high = c.upperDepth >= 4 && (c.depth < 4 || r.nextBoolean());
            int lo = high ? c.upperBottom : c.bottom, hi = high ? c.upperTop : c.top;
            if (hi - lo < 4) continue;
            BlockPos at = new BlockPos(x, lo + 1 + r.nextInt(hi - lo - 2), z);
            if (at.distSqr(near) > most * most || !open(level, at)) continue;
            int n = Math.min(cap - have, 1 + r.nextInt(squid ? HangingWatersConfig.glowSquidGroupMax() : HangingWatersConfig.fishGroupMax()));
            int look = TropicalFish.Pattern.values()[r.nextInt(TropicalFish.Pattern.values().length)].getPackedId();
            DyeColor body = BODY[r.nextInt(BODY.length)], marks = MARKS[r.nextInt(MARKS.length)];
            for (int i = 0; i < n; i++) {
                BlockPos p = i == 0 ? at : at.offset(r.nextInt(5) - 2, r.nextInt(3) - 1, r.nextInt(5) - 2);
                if (!open(level, p)) continue;
                WaterAnimal s = type.create(level);
                if (s == null) return out;
                s.moveTo(p.getX() + 0.5, p.getY() + 0.1, p.getZ() + 0.5, r.nextFloat() * 360F, 0F);
                if (!level.noCollision(s) || !EventHooks.checkSpawnPosition(s, level, MobSpawnType.NATURAL)) continue;
                EventHooks.finalizeMobSpawn(s, level, level.getCurrentDifficultyAt(p), MobSpawnType.NATURAL, null);
                if (s.isSpawnCancelled()) continue;
                if (s instanceof TropicalFish f) colour(f, look, body, marks);
                level.addFreshEntity(s);
                out.add(s);
            }
            return out;
        }
        return out;
    }

    /** One look for the whole shoal, never a red or orange one. */
    private static void colour(TropicalFish f, int pattern, DyeColor body, DyeColor marks) {
        var tag = new net.minecraft.nbt.CompoundTag();
        f.addAdditionalSaveData(tag);
        tag.putInt("Variant", pattern & 0xFFFF | (body.getId() & 0xFF) << 16 | (marks.getId() & 0xFF) << 24);
        f.readAdditionalSaveData(tag);
    }

    private static boolean open(ServerLevel level, BlockPos at) {
        if (!level.getFluidState(at).is(FluidTags.WATER) || !level.getBlockState(at).getCollisionShape(level, at).isEmpty()) return false;
        for (var d : net.minecraft.core.Direction.values()) if (!level.getFluidState(at.relative(d)).is(FluidTags.WATER)) return false;
        return true;
    }

    /** Turns a fish or squid of the deep back where the water ends just ahead of it (the water kin steer clear by themselves). */
    public static void onEntityTick(EntityTickEvent.Post e) {
        if (!(e.getEntity() instanceof WaterAnimal s) || s instanceof io.github.rowena151.endoverhaul.waterkin.WaterKin || s.level().isClientSide || s.getY() >= 0 || s.level().dimension() != Level.END || !s.isInWater()) return;
        // the game takes one away by chance once nobody was near for 600 ticks: not while somebody watches it, nor soon after
        if (s.tickCount % 20 == 0 && s.getNoActionTime() > 570 && io.github.rowena151.endoverhaul.entity.InSight.lately(s)) s.setNoActionTime(550);
        Vec3 v = s.getDeltaMovement();
        double far = v.length();
        if (far < 0.005) return;
        double look = (0.8 + far * 6) / far;
        BlockPos ahead = BlockPos.containing(s.getX() + v.x * look, s.getY() + s.getBbHeight() / 2 + v.y * look, s.getZ() + v.z * look);
        if (!s.level().getBlockState(ahead).isAir()) return;
        s.setDeltaMovement(v.scale(-0.6));
        if (s instanceof Squid q) q.setMovementVector((float) (-v.x / far * 0.2), (float) (-v.y / far * 0.1), (float) (-v.z / far * 0.2));
        else if (s instanceof Mob m) m.getNavigation().stop();
    }
}
