package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Sculk vein recession at the First Margin (ecosystem v2): once a dragon is resummoned, the sculk veins the First left
 * inside its domain recede one face per random tick, so the edge between the First's ground and the dragon's moves
 * both ways. Sculk veins random-tick through {@code SculkVeinRecedeMixin}; everywhere else the tick does nothing.
 */
public final class SculkRecession {
    private SculkRecession() {}

    /** Whether End block (x, z) lies in a domain that is alive again after a death (resummoned at least once). */
    public static boolean resummonedDomain(ServerLevel level, double x, double z) {
        if (level.dimension() != Level.END) return false;
        ClusterLattice l = EndLattice.get(level.getServer());
        int e = l.settings().endScale();
        Cluster c = EndZones.domainCluster(l, x / e, z / e);
        if (!c.inDomain(x / e, z / e)) return false;
        DomainRegistry.Entry entry = DomainRegistry.get(level.getServer()).peek(c.cell());
        return entry != null && entry.state() == DomainState.ACTIVE && entry.stateSince() > entry.firstSeen();
    }

    /** A sculk vein's random tick: inside a resummoned domain it loses one face (the last face takes the block). */
    public static void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        if (level.dimension() != Level.END || r.nextDouble() >= EndOverhaulConfig.sculkRecedeChance()) return;
        if (!resummonedDomain(level, pos.getX() + 0.5, pos.getZ() + 0.5)) return;
        level.setBlock(pos, recede(state, r), Block.UPDATE_ALL);
    }

    /** The vein with one of its faces gone, or air (or water, if waterlogged) when it had only one. */
    public static BlockState recede(BlockState state, RandomSource r) {
        List<Direction> faces = new ArrayList<>();
        for (Direction d : Direction.values())
            if (state.getValue(MultifaceBlock.getFaceProperty(d))) faces.add(d);
        if (faces.size() <= 1)
            return state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED)
                    && state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED)
                    ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
        return state.setValue(MultifaceBlock.getFaceProperty(faces.get(r.nextInt(faces.size()))), false);
    }
}
