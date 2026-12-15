package io.github.rowena151.endoverhaul.tear;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModDeadLattice;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.registry.ModTear;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Dimensional Tear framed (bestiary placed features): build a frame of {@code endoverhaul:tear_frame} blocks (Crying
 * Obsidian) tight around a tear, then give it a fresh Rift Gate (a pair not yet bound anywhere). The tear becomes a fixed
 * portal to a Dead Lattice pocket of its own, with one door back beside it (the same rooms an Ancient City's frame opens).
 */
public final class TearFraming {
    private TearFraming() {}

    public static final TagKey<Block> FRAME = TagKey.create(Registries.BLOCK, EndOverhaul.id("tear_frame"));
    /**
     * What a tear can be given to open it: a fresh Rift Gate. A Tether or Broken gate is half of a live pair in the rift
     * registry and is never destroyed, so it is refused.
     */
    public static boolean opens(ItemStack stack) {
        return stack.is(ModItems.RIFT_GATE.get());
    }

    /** Whether the tear at {@code pos} could open now: framed, and not inside the Dead Lattice (a door there would be a free exit). */
    public static boolean canOpen(Level level, BlockPos pos) {
        return !io.github.rowena151.endoverhaul.deadlattice.DeadLattice.isDead(level) && framed(level, column(level, pos));
    }

    /** The tear's blocks from the bottom up, if {@code pos} is part of one no taller than {@code tears.frameMaxHeight}. */
    public static List<BlockPos> column(Level level, BlockPos pos) {
        final int MAX_HEIGHT = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.tearFrameMaxHeight();
        List<BlockPos> out = new ArrayList<>();
        if (!isTear(level.getBlockState(pos))) return out;
        Direction.Axis axis = level.getBlockState(pos).getValue(DimensionalTearBlock.AXIS);
        BlockPos base = pos;
        for (int n = 0; n <= MAX_HEIGHT && isTear(level.getBlockState(base.below()), axis); n++) base = base.below();
        for (BlockPos p = base; isTear(level.getBlockState(p), axis) && out.size() <= MAX_HEIGHT; p = p.above()) out.add(p.immutable());
        if (out.size() > MAX_HEIGHT) out.clear();
        return out;
    }

    /**
     * Whether the tear made of {@code column} is framed: frame blocks on both ends of each of its rows (along the tear's
     * face), and under and over it, corners included.
     */
    public static boolean framed(Level level, List<BlockPos> column) {
        if (column.isEmpty()) return false;
        Direction.Axis axis = level.getBlockState(column.get(0)).getValue(DimensionalTearBlock.AXIS);
        Direction side = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
        BlockPos bottom = column.get(0).below(), top = column.get(column.size() - 1).above();
        for (BlockPos p : column)
            if (!isFrame(level, p.relative(side)) || !isFrame(level, p.relative(side.getOpposite()))) return false;
        for (BlockPos end : new BlockPos[] {bottom, top})
            for (int d = -1; d <= 1; d++) if (!isFrame(level, end.relative(side, d))) return false;
        return true;
    }

    /** Opens the framed tear at {@code pos} into a fixed portal. Returns whether it opened. */
    public static boolean open(ServerLevel level, BlockPos pos) {
        if (!canOpen(level, pos)) return false;
        List<BlockPos> column = column(level, pos);
        Direction.Axis axis = level.getBlockState(column.get(0)).getValue(DimensionalTearBlock.AXIS);
        BlockState portal = ModDeadLattice.DEAD_PORTAL.get().defaultBlockState().setValue(io.github.rowena151.endoverhaul.block.DeadPortalBlock.AXIS, axis);
        for (BlockPos p : column) level.setBlock(p, portal, Block.UPDATE_ALL);
        BlockPos mid = column.get(column.size() / 2);
        level.playSound(null, mid, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 1.0F, 0.5F);
        level.playSound(null, mid, SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.BLOCKS, 0.2F, 0.5F);
        level.sendParticles(ParticleTypes.SCULK_SOUL, mid.getX() + 0.5, mid.getY() + 0.5, mid.getZ() + 0.5, 24, 0.3, 1.0, 0.3, 0.02);
        return true;
    }

    private static boolean isTear(BlockState s) {
        return s.is(ModTear.DIMENSIONAL_TEAR.get());
    }

    private static boolean isTear(BlockState s, Direction.Axis axis) {
        return isTear(s) && s.getValue(DimensionalTearBlock.AXIS) == axis;
    }

    private static boolean isFrame(Level level, BlockPos p) {
        return level.getBlockState(p).is(FRAME);
    }
}
