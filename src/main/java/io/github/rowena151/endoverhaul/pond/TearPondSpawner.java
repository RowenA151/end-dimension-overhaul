package io.github.rowena151.endoverhaul.pond;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.TearCubeConfig;
import io.github.rowena151.endoverhaul.config.UnderConfig;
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
     * One attempt near {@code p}: looks at up to {@code spawnTries} columns for a pool (in a grotto, whose pools are few, {@code spawnTries} of its own). Returns what spawned (empty if
     * nothing). {@code tickingOnly} false lets a test that runs before the server ticks use merely loaded chunks.
     */
    public static List<Mob> trySpawnNear(ServerLevel level, ServerPlayer p, boolean tickingOnly) {
        List<Mob> out = new ArrayList<>();
        int range = EndOverhaulConfig.pondRange();
        AABB around = new AABB(p.blockPosition()).inflate(range, 128, range);
        int frogs = level.getEntitiesOfClass(TearFrog.class, around).size(), cubes = level.getEntitiesOfClass(TearCube.class, around).size();
        int frogCap = EndOverhaulConfig.pondFrogCap(), cubeCap = EndOverhaulConfig.pondCubeCap();
        boolean grotto = grotto(level, p.blockPosition());
        if (!grotto && frogs >= frogCap && cubes >= cubeCap) return out; // a grotto counts its own
        RandomSource r = level.random;
        int near = UnderConfig.grottoSpawnMin(), far = UnderConfig.grottoSpawnMax();
        if (grotto) around = new AABB(p.blockPosition()).inflate(far + 8, 2 * ROOFED, far + 8);
        for (int t = 0; t < (grotto ? UnderConfig.grottoSpawnTries() : EndOverhaulConfig.pondTries()); t++) {
            double angle = r.nextDouble() * Math.PI * 2, dist = grotto ? near + r.nextDouble() * (far - near) : range / 4.0 + r.nextDouble() * range * 0.75;
            int x = Mth.floor(p.getX() + Math.cos(angle) * dist), z = Mth.floor(p.getZ() + Math.sin(angle) * dist);
            BlockPos column = new BlockPos(x, 0, z);
            if (tickingOnly ? !level.isPositionEntityTicking(column) : !level.hasChunkAt(column)) continue;
            BlockPos pool = grotto ? null : poolSurface(level, x, z);
            if (pool == null) {
                // the open sky's pools are seen from above; a Weeping Grotto's only from inside it
                pool = roofedPool(level, new BlockPos(x, p.getBlockY() + ROOFED, z));
                if (pool == null || !grotto(level, pool)) continue;
                Mob one = inGrotto(level, pool, around);
                if (one != null) out.add(one);
                if (one != null || grotto) return out;
                continue;
            }
            String biome = level.getBiome(pool).unwrapKey().map(k -> k.location().toString()).orElse("");
            if (cubes < cubeCap && level.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL && EndOverhaulConfig.pondCubeBiomes().contains(biome) && r.nextDouble() < EndOverhaulConfig.pondCubeChance()) {
                int min = TearCubeConfig.groupMin(), n = Math.min(min + r.nextInt(TearCubeConfig.groupMax() - min + 1), cubeCap - cubes);
                for (int i = 0; i < n; i++) {
                    // the first on the pool that was found, the others on its surface near it (or in its place)
                    BlockPos at = i == 0 ? null : poolSurface(level, x + r.nextInt(7) - 3, z + r.nextInt(7) - 3);
                    int size = n > 1 ? 1 + r.nextInt(TearCubeConfig.groupSize()) : 0;
                    TearCube cube = cube(level, (at == null || Math.abs(at.getY() - pool.getY()) > 2 ? pool : at).above(), size);
                    if (cube != null) {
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

    /** How far over and under a player's feet a grotto's pools are looked for, blocks. */
    private static final int ROOFED = 14;

    private static boolean grotto(ServerLevel level, BlockPos at) {
        return level.getBiome(at).is(io.github.rowena151.endoverhaul.under.UnderBiomes.GROTTO_KEY);
    }

    /** The highest pool with open air over it from {@code from} down to twice {@link #ROOFED} under it, whatever rock lies between; null if none. */
    @Nullable
    private static BlockPos roofedPool(ServerLevel level, BlockPos from) {
        BlockPos.MutableBlockPos m = from.mutable();
        for (int i = 0; i <= 2 * ROOFED; i++, m.move(Direction.DOWN))
            if (level.getFluidState(m).isSource() && VoidDrifter.isTears(level.getFluidState(m)) && level.getBlockState(m.above()).isAir() && level.getBlockState(m.above(2)).isAir()) return m.immutable();
        return null;
    }

    /**
     * What comes up in a Weeping Grotto's pool: a frog where its own have gone, else a grown Tear Cube, few enough that the
     * drip can bud small ones off it ({@link io.github.rowena151.endoverhaul.under.WeepingStoneBlock#brood}) for the frogs to eat. Null if there are enough of both.
     */
    @Nullable
    public static Mob inGrotto(ServerLevel level, BlockPos pool, AABB around) {
        if (level.getEntitiesOfClass(TearFrog.class, around).size() < Math.min(UnderConfig.grottoFrogsMin(), EndOverhaulConfig.pondFrogCap())) {
            List<BlockPos> rim = rim(level, pool, EndOverhaulConfig.pondRimReach());
            var l = io.github.rowena151.endoverhaul.lattice.EndLattice.activeOrNull();
            if (rim.isEmpty() || !(spawn(level, ModTearPond.TEAR_FROG.get().create(level), rim.get(level.random.nextInt(rim.size()))) instanceof TearFrog frog)) return null;
            if (l != null) frog.setColour(io.github.rowena151.endoverhaul.under.WeepingGrottoFeature.frogColour(l, pool.getX(), pool.getZ()));
            frog.setPersistenceRequired(); // it stays, as the grotto's own do
            return frog;
        }
        // counted by size, or two that joined would make room for more
        int most = Math.min(UnderConfig.grottoCubes(), EndOverhaulConfig.pondCubeCap()) * UnderConfig.grottoCubeSize(), there = 0;
        for (TearCube c : level.getEntitiesOfClass(TearCube.class, around)) there += c.getSize();
        if (level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL || level.random.nextDouble() >= EndOverhaulConfig.pondCubeChance()
                || there >= most) return null;
        TearCube cube = null; // under a low roof a smaller one will do
        for (int size = UnderConfig.grottoCubeSize(); size > 0 && cube == null; size--) cube = cube(level, pool.above(), size);
        if (cube == null) return null;
        cube.setDrinkCooldown(TearCubeConfig.drinkTicks() + level.random.nextInt(TearCubeConfig.drinkTicks()));
        return cube;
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

    /** A Tear Cube at {@code at}, {@code size} big (0: as large as the game makes it), if one that big has room there. */
    @Nullable
    private static TearCube cube(ServerLevel level, BlockPos at, int size) {
        TearCube cube = ModTearPond.TEAR_CUBE.get().create(level);
        return spawn(level, cube, at, () -> {
            if (size > 0) cube.setSize(size, true);
        }) == null ? null : cube;
    }

    @Nullable
    private static Mob spawn(ServerLevel level, @Nullable Mob mob, BlockPos at) {
        return spawn(level, mob, at, () -> {});
    }

    /** {@code ready} makes it what it will be before its room is looked at: a slime takes a random size as it spawns. */
    @Nullable
    private static Mob spawn(ServerLevel level, @Nullable Mob mob, BlockPos at, Runnable ready) {
        if (mob == null) return null;
        mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
        EventHooks.finalizeMobSpawn(mob, level, level.getCurrentDifficultyAt(at), MobSpawnType.NATURAL, null);
        ready.run();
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
