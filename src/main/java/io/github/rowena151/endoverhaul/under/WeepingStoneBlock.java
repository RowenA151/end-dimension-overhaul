package io.github.rowena151.endoverhaul.under;

import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.sounds.SoundSource;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.fluid.VoidTearsBlock;
import io.github.rowena151.endoverhaul.pond.TearCube;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Weeping Stone (plan Dec 21, Weeping Grotto): wet, cyan-streaked End Stone that drips Void Tears in the End. On a
 * random tick (at {@code weepingGrotto.dripChance}, a quarter of it where the dragons above are gone) it drips onto the
 * first thing within {@code dripReach} below: a cauldron fills a level of Void Tears; a one-deep tear pool with a Tear
 * Cube of size 2 or more in it is a brood pool and may bud a tiny cube (cubes stay hostile), under {@code broodCap}.
 * Silk Touch keeps it; otherwise it drops End Stone.
 */
public class WeepingStoneBlock extends Block {
    public WeepingStoneBlock(BlockBehaviour.Properties props) {
        super(props);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        if (level.dimension() != Level.END) return;
        double chance = UnderConfig.weepingDripChance() * (DeepLife.quiet(level, pos) ? UnderConfig.weepingDripQuietShare() : 1.0);
        if (r.nextDouble() >= chance) return;
        drip(level, pos, r);
    }

    /** One drip from the stone at {@code pos}: fills a cauldron or feeds a brood pool below. Returns what it reached. Public for tests. */
    public static BlockPos drip(ServerLevel level, BlockPos pos, RandomSource r) {
        BlockPos.MutableBlockPos m = pos.mutable();
        for (int i = 0; i < UnderConfig.weepingDripReach(); i++) {
            m.move(0, -1, 0);
            BlockState s = level.getBlockState(m);
            if (s.isAir()) continue;
            if (s.is(Blocks.CAULDRON)) {
                fill(level, m.immutable(), ModUnder.VOID_TEARS_CAULDRON.get().defaultBlockState());
                return m.immutable();
            }
            if (s.is(ModUnder.VOID_TEARS_CAULDRON.get())) {
                if (s.getValue(LayeredCauldronBlock.LEVEL) < 3) fill(level, m.immutable(), s.cycle(LayeredCauldronBlock.LEVEL));
                return m.immutable();
            }
            if (s.getBlock() instanceof VoidTearsBlock && VoidTearsBlock.shallow(level, m)) {
                brood(level, m.immutable(), r);
                return m.immutable();
            }
            return null;
        }
        return null;
    }

    /** A drop lands in a cauldron: heard, and felt by a Sculk Sensor, as dripstone's is. */
    private static void fill(ServerLevel level, BlockPos pot, BlockState now) {
        level.setBlockAndUpdate(pot, now);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pot, GameEvent.Context.of(now));
        level.playSound(null, pot, ModSounds.VOID_TEARS_DRIP.get(), SoundSource.BLOCKS, 1.0F, 0.9F + level.random.nextFloat() * 0.2F);
    }

    /** A brood pool: a grown cube resting in it buds a tiny one, while few cubes are near. */
    public static TearCube brood(ServerLevel level, BlockPos pool, RandomSource r) {
        int range = UnderConfig.broodRange();
        var near = level.getEntitiesOfClass(TearCube.class, new AABB(pool).inflate(range));
        if (near.size() >= UnderConfig.broodCap()) return null;
        boolean parent = false;
        for (TearCube c : near) if (c.getSize() >= 2 && c.blockPosition().closerThan(pool, 2.5)) parent = true;
        if (!parent || r.nextDouble() >= UnderConfig.broodChance()) return null;
        TearCube bud = ModTearPond.TEAR_CUBE.get().create(level);
        if (bud == null) return null;
        bud.setSize(1, true);
        bud.moveTo(pool.getX() + 0.5, pool.getY() + 1.0, pool.getZ() + 0.5, r.nextFloat() * 360, 0);
        net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(bud, level, level.getCurrentDifficultyAt(pool), MobSpawnType.BREEDING, null);
        bud.setSize(1, true);
        bud.setMergeCooldown(io.github.rowena151.endoverhaul.config.TearCubeConfig.budJoinTicks()); // or its parent takes it straight back in
        level.addFreshEntity(bud);
        level.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.TEAR_SPRAY.get(), bud.getX(), pool.getY() + 0.95, bud.getZ(), 10, 0.25, 0.05, 0.25, 0.06);
        bud.playSound(ModSounds.TEAR_CUBE_JUMP.get(), 0.6F, 1.5F);
        return bud;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (r.nextInt(5) == 0 && level.getBlockState(pos.below()).isAir())
            level.addParticle(io.github.rowena151.endoverhaul.registry.ModWeather.TEAR_DRIP.get(), pos.getX() + 0.2 + r.nextDouble() * 0.6, pos.getY() - 0.05, pos.getZ() + 0.2 + r.nextDouble() * 0.6, 0, 0, 0);
    }
}
