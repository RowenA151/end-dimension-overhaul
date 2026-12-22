package io.github.rowena151.endoverhaul.pond;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.TearCubeConfig;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Tear Frogs and Tear Cubes appear at void-tear pools near players in the End, in loaded chunks only, up to a cap per
 * player for each. A found pool gets a few small cubes on its surface or a small group of frogs on its rim, by biome
 * ({@code tearPond.frogBiomes}, {@code cubeBiomes}). Wild frogs are ethereal and cubes despawn as monsters do, so
 * neither piles up.
 */
public final class TearPondSpawner {
    private TearPondSpawner() {}

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        if (level.getGameTime() % EndOverhaulConfig.pondInterval() != 0 || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        for (ServerPlayer p : level.players()) if (!p.isSpectator()) trySpawnNear(level, p, true);
    }

    /**
     * One attempt near {@code p}: looks at up to {@code spawnTries} columns for a pool. Returns what spawned (empty if
     * nothing). {@code tickingOnly} false lets a test that runs before the server ticks use merely loaded chunks.
     */
    public static List<Mob> trySpawnNear(ServerLevel level, ServerPlayer p, boolean tickingOnly) {
        List<Mob> out = new ArrayList<>();
        int range = EndOverhaulConfig.pondRange();
        AABB around = new AABB(p.blockPosition()).inflate(range, 128, range);
        int frogs = level.getEntitiesOfClass(TearFrog.class, around).size(), cubes = level.getEntitiesOfClass(TearCube.class, around).size();
        int frogCap = EndOverhaulConfig.pondFrogCap(), cubeCap = EndOverhaulConfig.pondCubeCap();
        if (frogs >= frogCap && cubes >= cubeCap) return out;
        RandomSource r = level.random;
        for (int t = 0; t < EndOverhaulConfig.pondTries(); t++) {
            double angle = r.nextDouble() * Math.PI * 2, dist = range / 4.0 + r.nextDouble() * range * 0.75;
            int x = Mth.floor(p.getX() + Math.cos(angle) * dist), z = Mth.floor(p.getZ() + Math.sin(angle) * dist);
            BlockPos column = new BlockPos(x, 0, z);
            if (tickingOnly ? !level.isPositionEntityTicking(column) : !level.hasChunkAt(column)) continue;
            BlockPos pool = poolSurface(level, x, z);
            if (pool == null) continue;
            String biome = level.getBiome(pool).unwrapKey().map(k -> k.location().toString()).orElse("");
            if (cubes < cubeCap && level.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL && EndOverhaulConfig.pondCubeBiomes().contains(biome) && r.nextDouble() < EndOverhaulConfig.pondCubeChance()) {
                int min = TearCubeConfig.groupMin(), n = Math.min(min + r.nextInt(TearCubeConfig.groupMax() - min + 1), cubeCap - cubes);
                for (int i = 0; i < n; i++) {
                    // the first on the pool that was found, the others on its surface near it (or in its place)
                    BlockPos at = i == 0 ? null : poolSurface(level, x + r.nextInt(7) - 3, z + r.nextInt(7) - 3);
                    if (spawn(level, ModTearPond.TEAR_CUBE.get().create(level), (at == null || Math.abs(at.getY() - pool.getY()) > 2 ? pool : at).above()) instanceof TearCube cube) {
                        if (n > 1) cube.setSize(1 + r.nextInt(TearCubeConfig.groupSize()), true);
                        cube.setDrinkCooldown(TearCubeConfig.drinkTicks() + r.nextInt(TearCubeConfig.drinkTicks()));
                        out.add(cube);
                    }
                }
                return out;
            }
            if (frogs < frogCap && EndOverhaulConfig.pondFrogBiomes().contains(biome) && r.nextDouble() < EndOverhaulConfig.pondFrogChance()) {
                List<BlockPos> rim = rim(level, pool, EndOverhaulConfig.pondRimReach());
                if (rim.isEmpty()) continue;
                int min = EndOverhaulConfig.pondFrogGroupMin(), max = Math.max(min, EndOverhaulConfig.pondFrogGroupMax());
                int n = Math.min(min + r.nextInt(max - min + 1), frogCap - frogs);
                for (int i = 0; i < n; i++) {
                    Mob frog = spawn(level, ModTearPond.TEAR_FROG.get().create(level), rim.get(r.nextInt(rim.size())));
                    if (frog != null) out.add(frog);
                }
                return out;
            }
        }
        return out;
    }

    /**
     * A Tear Cube on the pool at {@code pool} if its biome is one of {@code tearPond.cubeBiomes} and the spot takes it
     * (not on Peaceful); null if not. For the smoke test (the Breath Fen's pools, 2026-12-20).
     */
    @Nullable
    public static Mob cubeAt(ServerLevel level, BlockPos pool) {
        if (level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return null;
        String biome = level.getBiome(pool).unwrapKey().map(k -> k.location().toString()).orElse("");
        if (!EndOverhaulConfig.pondCubeBiomes().contains(biome)) return null;
        return spawn(level, ModTearPond.TEAR_CUBE.get().create(level), pool.above());
    }

    @Nullable
    private static Mob spawn(ServerLevel level, @Nullable Mob mob, BlockPos at) {
        if (mob == null) return null;
        mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
        EventHooks.finalizeMobSpawn(mob, level, level.getCurrentDifficultyAt(at), MobSpawnType.NATURAL, null);
        if (mob.isSpawnCancelled() || !level.noCollision(mob) || !EventHooks.checkSpawnPosition(mob, level, MobSpawnType.NATURAL)) return null;
        level.addFreshEntity(mob);
        return mob;
    }

    /** The void-tear block at the top of a column, with open air over it; null if the column's top isn't tears. */
    @Nullable
    public static BlockPos poolSurface(ServerLevel level, int x, int z) {
        return poolSurface(level, new BlockPos(x, io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.WORLD_SURFACE, x, z), z));
    }

    /** The same, looking down from {@code from} through air: the first block that isn't air must be tears. */
    @Nullable
    public static BlockPos poolSurface(Level level, BlockPos from) {
        BlockPos.MutableBlockPos m = from.mutable();
        while (m.getY() > level.getMinBuildHeight() && level.getBlockState(m).isAir()) m.move(Direction.DOWN);
        if (m.getY() <= level.getMinBuildHeight() || !VoidDrifter.isTears(level.getFluidState(m))) return null;
        BlockPos pos = m.immutable();
        return level.getBlockState(pos.above()).isAir() && level.getBlockState(pos.above(2)).isAir() ? pos : null;
    }

    /** Dry footing beside a pool, within {@code reach} blocks and a block of its surface height: where its frogs sit. */
    public static List<BlockPos> rim(Level level, BlockPos pool, int reach) {
        List<BlockPos> out = new ArrayList<>();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -reach; dx <= reach; dx++)
            for (int dz = -reach; dz <= reach; dz++)
                for (int dy = -1; dy <= 1; dy++) {
                    m.set(pool.getX() + dx, pool.getY() + dy, pool.getZ() + dz);
                    BlockState ground = level.getBlockState(m);
                    if (!ground.getFluidState().isEmpty() || !ground.isFaceSturdy(level, m, Direction.UP)) continue;
                    BlockPos feet = m.above();
                    if (level.getBlockState(feet).isAir() && level.getBlockState(feet.above()).isAir() && level.getFluidState(feet).isEmpty()) out.add(feet);
                }
        return out;
    }
}
