package io.github.rowena151.endoverhaul.stray;

import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.under.HeartveinBlock;
import io.github.rowena151.endoverhaul.under.MothRoostBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * What still clings to a Strayed Hall's platforms from the cave they were torn out of: tears standing in the grotto's basins,
 * the geode's crystals, a hollow's roosts on their twigs, the grey veins of a heart that stayed behind, a breach's moss
 * and cracked slate. It keeps off the ground before the doors, and the open floor of a fight stays open.
 */
final class StrayDressing {
    private StrayDressing() {}

    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** After a platform's floor, rock, pillars and walls stand. */
    static void dress(ServerLevel level, BlockPos middle, StrayLayout.Plan plan, int room, StraySkin skin, long seed) {
        StrayLayout.Room r = plan.rooms().get(room);
        StrayLayout.Kind kind = r.kind();
        BlockPos c = middle.offset(r.x(), r.y(), r.z());
        int reach = r.r() + 3;
        double thick = StrayLayout.thick(kind, r.r()), wide = thick < 7 ? 1.7 : 3.3;
        int[][] lies = new int[2 * reach + 1][2 * reach + 1];
        for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) lies[x + reach][z + reach] = StrayHallBuilder.lie(r, skin, x, z, seed);
        boolean[][] basins = basins(lies);
        for (int x = -reach; x <= reach; x++)
            for (int z = -reach; z <= reach; z++) {
                double d = Math.hypot(x, z), in = StrayLayout.in(kind, r.r(), x, z), roll = StrayHallBuilder.hash(seed, x, 101, z);
                int lie = lies[x + reach][z + reach];
                BlockPos floor = c.offset(x, lie, z);
                if (level.getBlockState(floor).isAir()) continue;
                boolean open = !kept(plan, room, x, z) && level.getBlockState(floor.above()).isAir(), rim = open && in < wide;
                switch (skin) {
                    case GROTTO -> {
                        if (basins[x + reach][z + reach]) level.setBlock(floor.above(), tears(), QUIET); // over the lamps down there
                        else if (kind == StrayLayout.Kind.ROUND && pool(x, z, r.r(), seed) && level.getBlockState(floor.above()).isAir()) level.setBlock(floor, tears(), QUIET);
                    }
                    case CRYSTAL -> {
                        if (rim && roll < 0.22) crystal(level, floor, roll < 0.05 ? 3 : roll < 0.1 ? 2 : 0, StrayHallBuilder.hash(seed, x, 102, z));
                        BlockPos root = under(level, floor);
                        if (roll > 0.8) level.setBlock(root.below(), cluster(Direction.DOWN), QUIET);
                    }
                    case LANTERN -> {
                        if (roll < 0.9 || in > thick * 0.7) continue;
                        BlockPos root = under(level, floor);
                        int n = 1 + (int) (StrayHallBuilder.hash(seed, x, 103, z) * 4);
                        for (int i = 1; i <= n; i++) level.setBlock(root.below(i), ModChorusWood.CHORUS_FENCE.get().defaultBlockState(), QUIET);
                    }
                    case HEART -> {
                        // the vessels ran out from the middle along the walls between its chambers, and hang torn from the rock's edge
                        if (Math.min(Math.abs(x), Math.abs(z)) > 0 || d < 3 || !level.getBlockState(floor.above()).isAir() || level.getBlockState(floor).is(skin.lamp().getBlock())) continue;
                        level.setBlock(floor, vein(z == 0 ? Direction.Axis.X : Direction.Axis.Z), QUIET);
                        BlockPos root = under(level, floor);
                        for (int i = 1; i <= 2 + (int) (roll * 9); i++) level.setBlock(root.below(i), vein(Direction.Axis.Y), QUIET);
                    }
                    case BREACH -> {
                        if (level.getBlockState(floor).is(skin.lamp().getBlock())) continue;
                        if (lie < -1 && roll < 0.35) level.setBlock(floor, ModUnder.BREATHING_SLATE.get().defaultBlockState(), QUIET);
                        else if (open && in < thick * 0.6 && StrayHallBuilder.patch(seed + 23, x, 0, z, 4) > 0.6) level.setBlock(floor, ModUnder.ABYSS_MOSS.get().defaultBlockState(), QUIET);
                    }
                }
            }
    }

    /** A lit pillar's top: in a Lantern Hollow's hall a twig reaches out from under its lamp, with a roost on it. */
    static void pillar(ServerLevel level, BlockPos lamp, int x, int z, StraySkin skin) {
        if (skin != StraySkin.LANTERN) return;
        Direction out = Math.abs(x) > Math.abs(z) ? (x > 0 ? Direction.WEST : Direction.EAST) : z > 0 ? Direction.NORTH : Direction.SOUTH;
        BlockPos twig = lamp.relative(out);
        if (!level.getBlockState(twig).isAir() || !level.getBlockState(twig.below()).isAir()) return;
        level.setBlock(twig, ModChorusWood.CHORUS_FENCE.get().defaultBlockState().setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(out.getOpposite()), true), QUIET);
        level.setBlock(twig.below(), ModUnder.MOTH_ROOST.get().defaultBlockState().setValue(MothRoostBlock.MOTHS, 1), QUIET);
    }

    /** What hangs from the end of a broken rib: {@code p} is the air under it. */
    static void tip(ServerLevel level, BlockPos p, StraySkin skin, double roll) {
        switch (skin) {
            case GROTTO -> level.setBlock(p.above(), ModUnder.WEEPING_STONE.get().defaultBlockState(), QUIET);
            case CRYSTAL -> level.setBlock(p, cluster(Direction.DOWN), QUIET);
            case LANTERN -> {
                level.setBlock(p, ModChorusWood.CHORUS_FENCE.get().defaultBlockState(), QUIET);
                if (roll < 0.4 && level.getBlockState(p.below()).isAir()) level.setBlock(p.below(), ModUnder.MOTH_ROOST.get().defaultBlockState(), QUIET);
            }
            case HEART -> {
                for (int i = 0; i < 1 + (int) (roll * 4) && level.getBlockState(p.below(i)).isAir(); i++) level.setBlock(p.below(i), vein(Direction.Axis.Y), QUIET);
            }
            case BREACH -> {
                if (roll < 0.5) level.setBlock(p, ModUnder.ABYSS_MOSS.get().defaultBlockState(), QUIET);
            }
        }
    }

    /** Ground that stays bare: where travellers arrive, before every door, on the neck between two lumps and the way to a side room's vault. */
    static boolean kept(StrayLayout.Plan plan, int room, int x, int z) {
        StrayLayout.Room r = plan.rooms().get(room);
        if (Math.abs(x) <= 3 && z < 6 - r.r() || StrayLayout.neck(r.kind(), x, z) || r.kind() == StrayLayout.Kind.STORE && Math.abs(x) <= 2) return true;
        for (StrayLayout.Door d : plan.doors()) {
            if (d.room() != room) continue;
            int dx = x - (d.x() - r.x()), dz = z - (d.z() - r.z()), out = dx * d.fx() + dz * d.fz();
            if (out < 5 && Math.abs(dx * d.fz() + dz * d.fx()) <= 3) return true;
        }
        return false;
    }

    /** Whether a small platform's puddle lies here: one deep, round one of its lamps, off the ways between the doors and well in from the ragged edge. */
    private static boolean pool(int x, int z, int r, long seed) {
        int i = (int) (StrayHallBuilder.hash(seed, 5, 104, 5) * 4);
        double t = (i + 0.5) * Math.PI / 2, d = r * 0.55;
        int px = (int) Math.round(Math.cos(t) * d), pz = (int) Math.round(Math.sin(t) * d);
        return Math.abs(x - px) <= 1 && Math.abs(z - pz) <= 1 && (x != px || z != pz) && Math.hypot(x, z) < r - 1.8 && Math.min(Math.abs(x), Math.abs(z)) > 1;
    }

    /** The columns one deep tears stand over: basins all of one depth, two or more down, with higher ground right round them. */
    static boolean[][] basins(int[][] lies) {
        int n = lies.length;
        boolean[][] seen = new boolean[n][n], out = new boolean[n][n];
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++) {
                if (seen[i][j] || lies[i][j] > -2) continue;
                List<int[]> basin = new ArrayList<>(List.of(new int[] {i, j}));
                seen[i][j] = true;
                boolean shut = true;
                for (int k = 0; k < basin.size(); k++)
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        int a = basin.get(k)[0] + d.getStepX(), b = basin.get(k)[1] + d.getStepZ();
                        if (a < 0 || b < 0 || a >= n || b >= n || lies[a][b] < lies[i][j]) shut = false;
                        else if (lies[a][b] == lies[i][j] && !seen[a][b]) {
                            seen[a][b] = true;
                            basin.add(new int[] {a, b});
                        }
                    }
                if (shut) for (int[] c : basin) out[c[0]][c[1]] = true;
            }
        return out;
    }

    /** The lowest block of the rock that hangs under a floor block. */
    private static BlockPos under(ServerLevel level, BlockPos floor) {
        BlockPos p = floor;
        for (int i = 0; i < 40 && !level.getBlockState(p.below()).isAir(); i++) p = p.below();
        return p;
    }

    /** A crystal {@code high} blocks tall under its point, or the point alone. */
    private static void crystal(ServerLevel level, BlockPos floor, int high, double roll) {
        if (high > 0) level.setBlock(floor, Blocks.CALCITE.defaultBlockState(), QUIET);
        for (int i = 1; i <= high; i++) level.setBlock(floor.above(i), Blocks.AMETHYST_BLOCK.defaultBlockState(), QUIET);
        level.setBlock(floor.above(high + 1), high > 0 || roll < 0.5 ? cluster(Direction.UP)
                : (roll < 0.75 ? Blocks.LARGE_AMETHYST_BUD : Blocks.MEDIUM_AMETHYST_BUD).defaultBlockState(), QUIET);
        if (high < 2) return;
        Direction side = Direction.from2DDataValue((int) (roll * 4));
        if (level.getBlockState(floor.above(2).relative(side)).isAir()) level.setBlock(floor.above(2).relative(side), cluster(side), QUIET);
    }

    private static BlockState cluster(Direction to) {
        return Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(AmethystClusterBlock.FACING, to);
    }

    private static BlockState tears() {
        return ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState();
    }

    /** Spent: no heart beats here. */
    private static BlockState vein(Direction.Axis axis) {
        return ModUnder.HEARTVEIN.get().defaultBlockState().setValue(HeartveinBlock.SPENT, true).setValue(RotatedPillarBlock.AXIS, axis);
    }
}
