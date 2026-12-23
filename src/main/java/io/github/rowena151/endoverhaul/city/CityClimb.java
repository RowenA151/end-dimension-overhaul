package io.github.rowena151.endoverhaul.city;

import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModCities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * Makes an End City climbable on foot, up to the altar on its tallest roof ({@link CityTops}). Vanilla's pieces are not:
 * where a slim tower ends two steps lie one over the other, a fat tower's ledges are three blocks apart, and a tower's
 * first ladder hangs over the hole in its house's upper floor and ends a leap short of the first step. So the steps wind
 * on, a fat tower gets a ladder up a corner and a gallery at the height of its doors, and the ladder a landing at each end.
 * Placed piece by piece after the template, and only inside the chunk being placed.
 */
public final class CityClimb {
    private CityClimb() {}

    /** The corner of a fat tower's shaft its ladder runs up, against the wall to its west: the same column in its base and middles, two in on its top. */
    private static final BlockPos SHAFT = new BlockPos(3, 0, 3), SHAFT_TOP = new BlockPos(5, 0, 5);
    /** By z, how far a fat tower's shaft reaches: from this x to 12 less it. 13: solid. */
    private static final int[] SHAFT_FROM = {13, 13, 5, 3, 3, 2, 2, 2, 3, 3, 5, 13, 13};

    /** Whether a template is a storey of a house, whose stairs are its way up. */
    static boolean house(String template) {
        return template.contains("floor") && !CityTops.narrow(template);
    }

    /** What lies within a house's walls. */
    static BoundingBox inside(BoundingBox b) {
        return new BoundingBox(b.minX() + 2, b.minY(), b.minZ() + 2, b.maxX() - 2, b.maxY(), b.maxZ() - 2);
    }

    private static boolean shaft(int x, int z) {
        return z >= 0 && z < 13 && x >= SHAFT_FROM[z] && x <= 12 - SHAFT_FROM[z];
    }

    /** Whether a cell of the shaft lies along its wall. */
    private static boolean rim(int x, int z) {
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (!shaft(x + dx, z + dz)) return true;
        return false;
    }

    /** Adds what one piece lacks. */
    public static void place(WorldGenLevel level, StructureTemplate made, String template, BlockPos pos, StructurePlaceSettings settings, CityState state) {
        BlockState north = ModChorusWood.CHORUS_LADDER.get().defaultBlockState().setValue(LadderBlock.FACING, settings.getRotation().rotate(Direction.NORTH));
        BlockState east = north.setValue(LadderBlock.FACING, settings.getRotation().rotate(Direction.EAST));
        BlockState step = worn(Blocks.PURPUR_SLAB.defaultBlockState(), state), ledge = step.setValue(SlabBlock.TYPE, SlabType.TOP), air = Blocks.AIR.defaultBlockState();
        // A ladder whose wall lies over a chunk's edge drops off as the template is placed.
        for (var rung : made.filterBlocks(pos, settings, Blocks.LADDER)) {
            BoundingBox box = settings.getBoundingBox();
            if ((box == null || box.isInside(rung.pos())) && level.getBlockState(rung.pos()).isAir()) CityTops.set(level, rung.pos(), settings, state, ModChorusWood.CHORUS_LADDER.get().withPropertiesOf(rung.state()));
        }
        switch (template) {
            case "tower_base" -> { // vanilla's first step is a leap from the ladder's last rung: one rung more, and a step beside it
                put(level, pos, settings, state, 3, 3, 4, north);
                put(level, pos, settings, state, 2, 3, 4, step);
            }
            case "tower_top" -> {
                // its last step lies right over the third before it: on to where the next of the winding steps would be
                put(level, pos, settings, state, 4, 0, 3, air);
                put(level, pos, settings, state, 5, 0, 3, air); // headroom on the way round
                put(level, pos, settings, state, 3, 0, 4, step);
            }
            case "fat_tower_base" -> {
                for (int y = -2; y <= 0; y++) put(level, pos, settings, state, 6, y, 7, north);
                for (int y = 1; y <= 3; y++) put(level, pos, settings, state, SHAFT.getX(), y, SHAFT.getZ(), east);
            }
            case "fat_tower_middle" -> {
                for (int x = 0; x < 13; x++) for (int z = 0; z < 13; z++) if (shaft(x, z) && rim(x, z)) put(level, pos, settings, state, x, 0, z, ledge);
                put(level, pos, settings, state, 7, 1, 2, air); // vanilla's ledges at the doors, now in the gallery's way
                put(level, pos, settings, state, 5, 1, 10, air);
                // two of its lamps would hang in the face of whoever walks round: one up, over their heads
                put(level, pos, settings, state, 8, 2, 3, air);
                put(level, pos, settings, state, 4, 2, 9, air);
                if (state == CityState.DOMAIN) {
                    put(level, pos, settings, state, 8, 3, 3, lamp(settings, Direction.SOUTH));
                    put(level, pos, settings, state, 4, 3, 9, lamp(settings, Direction.NORTH));
                }
                for (int y = 0; y <= 7; y++) put(level, pos, settings, state, SHAFT.getX(), y, SHAFT.getZ(), east);
            }
            case "fat_tower_top" -> put(level, pos, settings, state, SHAFT_TOP.getX(), 0, SHAFT_TOP.getZ(), east);
            default -> {}
        }
        if (!house(template)) return;
        if (state == CityState.DECAYING) stairs(level, made, pos, settings);
        // The landings under a tower's ladder, wherever over the hole in the upper floor the tower came to stand.
        if (template.equals("second_floor_2")) fill(level, pos, settings, state, ledge, 5, 8, 7, 7);
        if (template.equals("third_floor_2")) {
            fill(level, pos, settings, state, ledge, 4, 7, 5, 7);
            fill(level, pos, settings, state, ledge, 7, 9, 9, 9); // from the head of the stairs to the arch before it
        }
    }

    /** Lays {@code s} over what is open of an upper floor. */
    private static void fill(WorldGenLevel level, BlockPos pos, StructurePlaceSettings settings, CityState state, BlockState s, int x0, int x1, int z0, int z1) {
        BoundingBox box = settings.getBoundingBox();
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) {
                BlockPos q = CityTops.at(pos, settings, new BlockPos(x, 4, z));
                if ((box == null || box.isInside(q)) && level.getBlockState(q).isAir()) CityTops.set(level, q, settings, state, s);
            }
    }

    /** The floors and stairs within a ruined house's walls that decay took go back, worn. */
    private static void stairs(WorldGenLevel level, StructureTemplate made, BlockPos pos, StructurePlaceSettings settings) {
        BoundingBox in = inside(made.getBoundingBox(settings, pos));
        for (Block b : new Block[] {Blocks.PURPUR_BLOCK, Blocks.PURPUR_STAIRS, Blocks.PURPUR_SLAB})
            for (var part : made.filterBlocks(pos, settings, b))
                if (in.isInside(part.pos()) && (settings.getBoundingBox() == null || settings.getBoundingBox().isInside(part.pos())) && gone(level.getBlockState(part.pos())))
                    CityTops.set(level, part.pos(), settings, CityState.DECAYING, worn(part.state(), CityState.DECAYING));
    }

    /** Whether decay left nothing to stand on: not what it put in a floor's place on purpose (a pool, the First's stone, moss). */
    private static boolean gone(BlockState s) {
        return !s.blocksMotion() && s.getFluidState().isEmpty();
    }

    private static BlockState lamp(StructurePlaceSettings settings, Direction out) {
        return Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, settings.getRotation().rotate(out));
    }

    private static BlockState worn(BlockState s, CityState state) {
        BlockState w = state == CityState.DECAYING ? ModCities.crumbledShape(s) : null;
        return w == null ? s : w;
    }

    private static void put(WorldGenLevel level, BlockPos pos, StructurePlaceSettings settings, CityState state, int x, int y, int z, BlockState s) {
        CityTops.set(level, CityTops.at(pos, settings, new BlockPos(x, y, z)), settings, state, s);
    }
}
