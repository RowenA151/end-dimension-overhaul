package io.github.rowena151.endoverhaul.lift;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.first.Wayfinder;
import io.github.rowena151.endoverhaul.first.Wells;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.structure.ArrivalRoomStructure;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndRodBlock;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * End Rod uses beyond light (2026-12-16; the Lift Pad and light columns are in {@link LiftPadBlockEntity} and
 * {@link EndRodColumns}): an End Rod set on a Wayfinder stone (crying obsidian over obsidian, the First's marker) in the
 * End swings to point at the nearest First well; Void Motes perch on rods and
 * Puffwisps roost about them (see {@code VoidMote} and {@code Puffwisp}, which use {@link #nearestRod}).
 */
public final class EndRodUses {
    private EndRodUses() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EndRodUses::onPlace);
        NeoForge.EVENT_BUS.addListener(EndRodUses::onTooltip);
    }

    private static void onPlace(BlockEvent.EntityPlaceEvent e) {
        if (!e.getPlacedBlock().is(Blocks.END_ROD) || !(e.getLevel() instanceof ServerLevel sl) || !Level.END.equals(sl.dimension())) return;
        if (!EndOverhaulConfig.rodWayfinderStones() || !onWayfinderStone(sl, e.getPos())) return;
        FirstWellSites.Site well = orient(sl, e.getPos());
        if (e.getEntity() instanceof Player p) {
            Direction d = sl.getBlockState(e.getPos()).getValue(EndRodBlock.FACING);
            p.displayClientMessage(well == null ? Component.translatable("message.endoverhaul.wayfinder_rod.none")
                    : Component.translatable("message.endoverhaul.wayfinder_rod.points",
                            Component.translatable("message.endoverhaul.wayfinder_rod." + d.getSerializedName()),
                            String.format(java.util.Locale.ROOT, "%,d", Math.round(well.distance(e.getPos().getX(), e.getPos().getZ())))), true);
        }
        sl.playSound(null, e.getPos(), ModSounds.CRYSTAL_RING.get(), SoundSource.BLOCKS, 1.0F, 0.8F);
        sl.sendParticles(ParticleTypes.END_ROD, e.getPos().getX() + 0.5, e.getPos().getY() + 0.5, e.getPos().getZ() + 0.5, 8, 0.2, 0.2, 0.2, 0.02);
    }

    /**
     * A Wayfinder stone under {@code rod}: crying obsidian over obsidian, directly or with a purpur pillar between as
     * the First build theirs in a village.
     */
    public static boolean onWayfinderStone(Level level, BlockPos rod) {
        if (!level.getBlockState(rod.below()).is(Blocks.CRYING_OBSIDIAN)) return false;
        var under = level.getBlockState(rod.below(2));
        return under.is(Blocks.OBSIDIAN) || under.is(Blocks.PURPUR_PILLAR) && level.getBlockState(rod.below(3)).is(Blocks.OBSIDIAN);
    }

    /**
     * Turns the rod at {@code rod} toward the nearest First well (by the larger axis), or straight up if there is none in reach. Returns the target. Targets
     * closer than {@code endRods.wayfinderIgnoreWithin} are passed over, so a stone built at a well points on to the next one.
     * The arrival court's own stone looks out to {@code firstWells.locateFar}: its rod was turned by as wide a search, and one set in its place must not lose the way.
     */
    @Nullable
    public static FirstWellSites.Site orient(ServerLevel level, BlockPos rod) {
        int skip = EndOverhaulConfig.rodWayfinderIgnoreWithin();
        FirstWellSites.Site g = (atArrival(level, rod) ? Wells.locateFar(level, rod.getX(), rod.getZ(), skip) : Wells.locate(level, rod.getX(), rod.getZ(), skip)).orElse(null);
        Direction d = g == null ? Direction.UP : Wayfinder.pointing(g.x() - rod.getX(), g.z() - rod.getZ());
        var state = level.getBlockState(rod);
        if (state.is(Blocks.END_ROD) && state.getValue(EndRodBlock.FACING) != d)
            level.setBlock(rod, state.setValue(EndRodBlock.FACING, d), Block.UPDATE_ALL);
        return g;
    }

    /** Whether {@code pos} lies in an arrival hall or its court. */
    private static boolean atArrival(ServerLevel level, BlockPos pos) {
        return level.structureManager().getStructureWithPieceAt(pos, s -> s.value() instanceof ArrivalRoomStructure).isValid();
    }

    /** {@link #nearestRod(Level, BlockPos, int, int, int)} in a flattened box: {@code range} / 2 + 1 up and down. */
    @Nullable
    public static BlockPos nearestRod(Level level, BlockPos centre, int range) {
        return nearestRod(level, centre, range, range / 2 + 1, range / 2 + 1);
    }

    /** The nearest End Rod to {@code centre} within {@code range} blocks sideways, {@code down} below and {@code up} above, or null. Loaded chunks only. */
    @Nullable
    public static BlockPos nearestRod(Level level, BlockPos centre, int range, int down, int up) {
        return nearestRod(level, centre, range, down, up, p -> true);
    }

    /** {@link #nearestRod(Level, BlockPos, int, int, int)}, only of the rods {@code fit} takes. */
    @Nullable
    public static BlockPos nearestRod(Level level, BlockPos centre, int range, int down, int up, java.util.function.Predicate<BlockPos> fit) {
        if (range <= 0) return null;
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -range; dx <= range; dx++)
            for (int dz = -range; dz <= range; dz++) {
                int x = centre.getX() + dx, z = centre.getZ() + dz;
                if (!level.hasChunk(x >> 4, z >> 4)) continue;
                for (int dy = -down; dy <= up; dy++) {
                    double d = dx * dx + dy * dy + dz * dz;
                    if (d >= bestD) continue;
                    if (level.getBlockState(p.set(x, centre.getY() + dy, z)).is(Blocks.END_ROD) && fit.test(p)) {
                        best = p.immutable();
                        bestD = d;
                    }
                }
            }
        return best;
    }

    /** One line on the vanilla End Rod saying what it does in this End. */
    private static void onTooltip(ItemTooltipEvent e) {
        if (e.getItemStack().is(Items.END_ROD))
            e.getToolTip().add(Math.min(1, e.getToolTip().size()), Component.translatable("tooltip.endoverhaul.end_rod").withStyle(ChatFormatting.GRAY));
    }
}
