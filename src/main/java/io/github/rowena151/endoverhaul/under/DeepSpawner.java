package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.config.HushedConfig;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import io.github.rowena151.endoverhaul.fluid.VoidTearsBlock;
import io.github.rowena151.endoverhaul.peeled.Peeled;
import io.github.rowena151.endoverhaul.pond.TearFrog;
import io.github.rowena151.endoverhaul.pond.TearPondSpawner;
import io.github.rowena151.endoverhaul.registry.ModPeeled;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Who walks the deep layer's shoals near a player down there: the Peeled, more of them than anywhere above (Rowen, 2026-12-23:
 * "some Peeled spawn down there, in higher numbers"), and Tear Frogs at the shoals' tear pools (approved 2026-12-20). The
 * spawners of the land above look down from the sky and never see either place. Seam Crawlers and Void Drifters have their own.
 */
public final class DeepSpawner {
    private DeepSpawner() {}

    /** How near and how far from a player they appear, and how far over and under, blocks. */
    private static final int NEAR = 20, FAR = 52, TALL = 16;

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        long time = level.getGameTime();
        boolean peeled = time % HushedConfig.peeledInterval() == 0 && level.getDifficulty() != Difficulty.PEACEFUL, frogs = time % HushedConfig.frogInterval() == 0;
        if (!peeled && !frogs || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || p.getY() >= UnderConfig.biomeTop()) continue;
            if (peeled) peeledNear(level, p.blockPosition(), true);
            if (frogs) frogNear(level, p.blockPosition(), true);
        }
    }

    /** One attempt at a Peeled near {@code near}; null if none came. {@code tickingOnly} false: loaded chunks will do (tests). */
    @Nullable
    public static Peeled peeledNear(ServerLevel level, BlockPos near, boolean tickingOnly) {
        if (count(level, ModPeeled.PEELED.get(), near, FAR + 16) >= HushedConfig.peeledCap()) return null;
        for (int t = 0; t < HushedConfig.lifeTries(); t++) {
            BlockPos from = pick(level, near, tickingOnly);
            BlockPos feet = from == null ? null : ground(level, from);
            if (feet == null || count(level, ModPeeled.PEELED.get(), feet, HushedConfig.peeledApart()) > 0) continue;
            if (spawn(level, ModPeeled.PEELED.get(), feet) instanceof Peeled p) return p;
        }
        return null;
    }

    /** One attempt at a Tear Frog by a shoal's pool near {@code near}; null if none came. */
    @Nullable
    public static TearFrog frogNear(ServerLevel level, BlockPos near, boolean tickingOnly) {
        if (count(level, ModTearPond.TEAR_FROG.get(), near, FAR + 16) >= HushedConfig.frogCap()) return null;
        // the pools are small and few: only a section whose palette holds tears is looked through, from a random chunk on
        int reach = FAR >> 4, side = 2 * reach + 1, start = level.random.nextInt(side * side);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int n = 0; n < side * side; n++) {
            int i = (start + n) % (side * side), cx = (near.getX() >> 4) - reach + i % side, cz = (near.getZ() >> 4) - reach + i / side;
            if (tickingOnly ? !level.isPositionEntityTicking(new BlockPos(cx << 4, 0, cz << 4)) : !level.hasChunk(cx, cz)) continue;
            LevelChunk chunk = level.getChunk(cx, cz);
            for (int sy = (VoidTearsBlock.SEA_LEVEL >> 4) + 1; sy <= UnderConfig.biomeTop() >> 4; sy++) {
                LevelChunkSection section = chunk.getSection(chunk.getSectionIndexFromSectionY(sy));
                if (section.hasOnlyAir() || !section.maybeHas(st -> VoidDrifter.isTears(st.getFluidState()))) continue;
                for (int k = 0; k < 4096; k++) {
                    var fluid = section.getFluidState(k & 15, k >> 8, k >> 4 & 15);
                    if (!fluid.isSource() || !VoidDrifter.isTears(fluid)) continue;
                    m.set((cx << 4) + (k & 15), (sy << 4) + (k >> 8), (cz << 4) + (k >> 4 & 15));
                    if (!level.getBlockState(m.above()).isAir() || m.closerThan(near, NEAR / 2.0) || !UnderBiomes.deep(level.getBiome(m))) continue;
                    TearFrog f = frogAt(level, m.immutable());
                    if (f != null) return f;
                    break; // no room by this pool: on to the next section
                }
            }
        }
        return null;
    }

    /** A Tear Frog on the rim of {@code pool}, or null if it has no dry rim. */
    @Nullable
    public static TearFrog frogAt(ServerLevel level, BlockPos pool) {
        List<BlockPos> rim = TearPondSpawner.rim(level, pool, 2);
        if (rim.isEmpty() || !(spawn(level, ModTearPond.TEAR_FROG.get(), rim.get(level.random.nextInt(rim.size()))) instanceof TearFrog f)) return null;
        f.setColour(TearFrog.Colour.TEAL); // the deep's own light
        return f;
    }

    /** An open block somewhere round {@code near}, or null. */
    @Nullable
    private static BlockPos pick(ServerLevel level, BlockPos near, boolean tickingOnly) {
        RandomSource r = level.random;
        double a = r.nextDouble() * Math.PI * 2, d = NEAR + r.nextDouble() * (FAR - NEAR);
        BlockPos at = BlockPos.containing(near.getX() + Math.cos(a) * d, Math.min(near.getY() + r.nextInt(2 * TALL) - TALL / 2, UnderConfig.biomeTop() - 1), near.getZ() + Math.sin(a) * d);
        if (at.getY() <= VoidTearsBlock.SEA_LEVEL || (tickingOnly ? !level.isPositionEntityTicking(at) : !level.hasChunkAt(at))) return null;
        return level.getBlockState(at).isAir() ? at : null;
    }

    /** Where a Peeled could stand under {@code from}: a shoal's dry rock in the deep, with room for its height; null if nowhere. */
    @Nullable
    public static BlockPos ground(ServerLevel level, BlockPos from) {
        BlockPos.MutableBlockPos m = from.mutable();
        for (int i = 0; i < 2 * TALL && m.getY() > VoidTearsBlock.SEA_LEVEL + 1; i++, m.move(Direction.DOWN)) {
            BlockState under = level.getBlockState(m.below());
            if (under.isAir()) continue;
            BlockPos feet = m.immutable();
            boolean stands = under.getFluidState().isEmpty() && under.isFaceSturdy(level, feet.below(), Direction.UP) && UnderBiomes.deep(level.getBiome(feet));
            for (int k = 0; stands && k < 3; k++) stands = level.getBlockState(feet.above(k)).isAir();
            return stands ? feet : null;
        }
        return null;
    }

    private static int count(ServerLevel level, EntityType<? extends Entity> type, BlockPos at, int range) {
        return level.getEntities(type, new AABB(at).inflate(range, 40, range), Entity::isAlive).size();
    }

    @Nullable
    private static Mob spawn(ServerLevel level, EntityType<? extends Mob> type, BlockPos feet) {
        Mob mob = type.create(level);
        if (mob == null) return null;
        mob.moveTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, level.random.nextFloat() * 360F, 0);
        if (!level.noCollision(mob) || !EventHooks.checkSpawnPosition(mob, level, MobSpawnType.NATURAL)) return null;
        EventHooks.finalizeMobSpawn(mob, level, level.getCurrentDifficultyAt(feet), MobSpawnType.NATURAL, null);
        return !mob.isSpawnCancelled() && level.addFreshEntity(mob) ? mob : null;
    }
}
