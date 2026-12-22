package io.github.rowena151.endoverhaul.chorus;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Driftvine (Rowen asked for the pith trees' own climbable vine with a food that isn't chorus): it hangs from a pith
 * tree's branches and Pith Joints and grows downward like weeping vines. Segments ripen on random ticks and bear
 * pale blue-violet Driftberries, picked by hand; eaten, a berry gives a little Slow Falling. Climbable (tag
 * {@code minecraft:climbable}); broken with shears it gives string. The rules shared by the tip and the body.
 */
public final class Driftvine {
    private Driftvine() {}

    public static final BooleanProperty BERRIES = BlockStateProperties.BERRIES;
    public static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 16.0, 15.0);

    /** Hangs from its own kind, any sturdy underside, or a pith tree's own parts (whose undersides aren't all full). */
    public static boolean canHang(LevelReader level, BlockPos pos) {
        BlockPos up = pos.above();
        BlockState s = level.getBlockState(up);
        return s.is(ModChorus.DRIFTVINE.get()) || s.is(ModChorus.DRIFTVINE_PLANT.get()) || s.is(ModChorus.PITH_JOINT.get())
                || s.is(ModChorusWood.CHORUS_PITH.get()) || s.is(ModChorusWood.CHORUS_WOOD.get())
                || s.is(ModChorusWood.PITH_LIMB.get()) || s.is(ModChorusWood.CHORUS_FRONDS.get()) || s.isFaceSturdy(level, up, Direction.DOWN);
    }

    /** Picks the berries of a ripe segment. */
    public static InteractionResult pick(@Nullable Entity who, BlockState state, Level level, BlockPos pos) {
        if (!state.getValue(BERRIES)) return InteractionResult.PASS;
        Block.popResource(level, pos, new ItemStack(ModChorus.DRIFTBERRIES.get()));
        level.playSound(null, pos, ModSounds.CHORUS_PICK.get(), SoundSource.BLOCKS, 1.0F, Mth.randomBetween(level.random, 1.1F, 1.4F));
        BlockState picked = state.setValue(BERRIES, false);
        level.setBlock(pos, picked, Block.UPDATE_CLIENTS);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(who, picked));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** A random tick's chance to ripen. */
    public static void ripen(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        if (!state.getValue(BERRIES) && r.nextDouble() < EndOverhaulConfig.driftvineRipenChance())
            level.setBlock(pos, state.setValue(BERRIES, true), Block.UPDATE_CLIENTS);
    }

    /** Segments in the vine above {@code pos} (not counting it). */
    public static int lengthAbove(LevelReader level, BlockPos pos) {
        int n = 0;
        BlockPos.MutableBlockPos q = pos.mutable().move(Direction.UP);
        while (n < 64 && (level.getBlockState(q).is(ModChorus.DRIFTVINE.get()) || level.getBlockState(q).is(ModChorus.DRIFTVINE_PLANT.get()))) {
            n++;
            q.move(Direction.UP);
        }
        return n;
    }

    /**
     * Hangs a vine of up to {@code length} segments below {@code from} (world gen and tree growth): stops at the first
     * block that isn't air. Returns the segments placed.
     */
    public static int hang(LevelAccessor level, BlockPos from, int length, RandomSource r) {
        int n = 0;
        while (n < length && level.isEmptyBlock(from.below(n + 1)) && from.below(n + 1).getY() > level.getMinBuildHeight()) n++;
        if (n == 0) return 0;
        double berries = EndOverhaulConfig.driftvineGenBerries();
        for (int i = 1; i <= n; i++) {
            boolean tip = i == n;
            BlockState s = (tip ? ModChorus.DRIFTVINE.get().defaultBlockState().setValue(DriftvineBlock.AGE, Math.min(25, 14 + r.nextInt(8)))
                    : ModChorus.DRIFTVINE_PLANT.get().defaultBlockState()).setValue(BERRIES, r.nextDouble() < berries);
            level.setBlock(from.below(i), s, Block.UPDATE_CLIENTS);
        }
        return n;
    }
}
