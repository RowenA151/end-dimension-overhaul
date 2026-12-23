package io.github.rowena151.endoverhaul.city;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

/**
 * What the First did on top of an End City's houses and along its bridges (docs/23): chorus beds, the first courses of a
 * storey nobody finished under the crane that was setting them, or a mast where ships were tied up, with seats for those
 * who waited. A bridge carries arches, whole or never closed. In a Decaying City the mast is a stump, the yard lies beside it and the
 * chorus has lost its crowns.
 *
 * <p>Laid out as a list of parts from the seed alone, in the template's own coordinates, so a city that dies later
 * ({@link CityRuntimeDecay}) knows which blocks were its own. A tower that rises from a roof is placed after it and takes
 * its room back; everything lies on the wide side it leaves free.
 */
public final class CityTerraces {
    private CityTerraces() {}

    public static final int GARDEN = 0, COURSES = 1, MAST = 2;
    /** How far over a roof its things reach: nothing may fly through there (a lift's beam). */
    static final int HEIGHT = 10;
    /** Salts of the seed's rolls: whether there is anything, what it is, how a plant grew, what fell. */
    private static final int HAS = 140, KIND = 141, GROWTH = 142, FALLEN = 146;
    /** How high the unfinished wall stands, from its corner on. */
    private static final int[] COURSE = {5, 5, 4, 3, 3, 2, 1};

    /** One block: {@code stands} on the one below it, or is held from the side or above. */
    public record Part(int x, int y, int z, BlockState state, boolean stands) {}

    /** The side of a house's roof, 0 of what is none. */
    private static int side(String template) {
        return switch (template) {
            case "base_roof" -> 12;
            case "second_roof" -> 14;
            case "third_roof" -> 16;
            default -> 0;
        };
    }

    static boolean roof(String template) {
        return side(template) > 0;
    }

    public static boolean has(String template) {
        return roof(template) || template.equals("bridge_piece");
    }

    private static double roll(long seed, BlockPos corner, int salt) {
        return CityState.roll(seed, corner.getX(), corner.getY(), corner.getZ(), salt);
    }

    /** What the seed has on the piece whose template lies at {@code corner}: for a bridge 0 is an arch, 1 one that was never closed. -1: nothing. */
    public static int kind(long seed, String template, BlockPos corner) {
        if (!has(template) || roll(seed, corner, HAS) >= (roof(template) ? EndOverhaulConfig.cityRoofsUsed() : EndOverhaulConfig.cityBridgesDressed())) return -1;
        double k = roll(seed, corner, KIND);
        if (!roof(template)) return k < 0.5 ? 0 : 1;
        return k < 0.4 ? GARDEN : k < 0.75 ? COURSES : MAST;
    }

    /** Sets what the seed has on a piece. */
    static void fit(CityRooms r, long seed, String template, BlockPos corner, StructurePlaceSettings settings) {
        fit(r, seed, template, corner, settings, kind(seed, template, corner));
    }

    static void fit(CityRooms r, long seed, String template, BlockPos corner, StructurePlaceSettings settings, int kind) {
        for (Part p : plan(seed, template, corner, settings, kind, r.worn)) r.put(p.x, p.y, p.z, p.state, p.stands);
    }

    /** Every part, from below up. */
    public static List<Part> plan(long seed, String template, BlockPos corner, StructurePlaceSettings settings, int kind, boolean worn) {
        Plan p = new Plan(side(template), worn, settings, new double[]{roll(seed, corner, GROWTH), roll(seed, corner, GROWTH + 1), roll(seed, corner, GROWTH + 2), roll(seed, corner, GROWTH + 3)});
        if (kind < 0) return p.parts;
        if (!roof(template)) p.bridge(kind == 0);
        else switch (kind) {
            case GARDEN -> p.garden();
            case COURSES -> p.courses();
            default -> p.mast();
        }
        p.parts.sort(Comparator.comparingInt(Part::y));
        return p.parts;
    }

    /**
     * A living city that died: what stood on this piece crumbles, and whatever no longer stands on anything (a yard, a sail, a
     * hanging stone, a plant's crown, all of a stack whose floor went) is gone. Only the blocks the city itself put there, and
     * none where another of its {@code pieces} lies: a bridge that passes over a roof is no yard.
     */
    static int fall(ServerLevel end, TemplateStructurePiece piece, String template, BoundingBox inChunk, List<StructurePiece> pieces) {
        long seed = end.getSeed();
        BlockPos corner = piece.templatePosition();
        StructurePlaceSettings settings = piece.placeSettings();
        int changed = 0;
        for (Part p : plan(seed, template, corner, settings, kind(seed, template, corner), false)) {
            BlockPos q = CityTops.at(corner, settings, new BlockPos(p.x, p.y, p.z));
            if (!inChunk.isInside(q) || pieces.stream().anyMatch(o -> o != piece && o.getBoundingBox().isInside(q))) continue;
            BlockState was = CityStone.of(CityState.DOMAIN, p.state.rotate(settings.getRotation())), old = ModCities.crumbledShape(was), now = end.getBlockState(q);
            BlockState grown = FirstGrowth.over(was, seed, q.getX(), q.getY(), q.getZ(), EndOverhaulConfig.cityFirstObsidian(), EndOverhaulConfig.cityFirstCrying()); // what the decay may have made of it
            if (!now.is(was.getBlock()) && (old == null || !now.is(old.getBlock())) && (grown == null || !now.is(grown.getBlock()))) continue;
            BlockState to = null;
            if (end.getBlockState(q.below()).isAir()) to = Blocks.AIR.defaultBlockState();
            else if (old != null && now.is(was.getBlock()) && !piece.getBoundingBox().isInside(q)
                    && CityState.roll(seed, q.getX(), q.getY(), q.getZ(), FALLEN) < EndOverhaulConfig.cityCrumble()) to = old;
            if (to == null) continue;
            end.setBlock(q, to, Block.UPDATE_CLIENTS);
            changed++;
        }
        return changed;
    }

    /** Where the parts on this piece of a city lie that no other piece has taken. For tests. */
    public static List<BlockPos> cells(long seed, TemplateStructurePiece piece, String template, List<StructurePiece> pieces) {
        BlockPos corner = piece.templatePosition();
        return plan(seed, template, corner, piece.placeSettings(), kind(seed, template, corner), false).stream()
                .map(p -> CityTops.at(corner, piece.placeSettings(), new BlockPos(p.x, p.y, p.z)))
                .filter(q -> pieces.stream().noneMatch(o -> o != piece && o.getBoundingBox().isInside(q))).toList();
    }

    private static final class Plan {
        final List<Part> parts = new ArrayList<>();
        final int n;
        final boolean worn;
        final StructurePlaceSettings settings;
        final double[] rolls;

        Plan(int n, boolean worn, StructurePlaceSettings settings, double[] rolls) {
            this.n = n;
            this.worn = worn;
            this.settings = settings;
            this.rolls = rolls;
        }

        void column(int x, int y, int z, BlockState... up) {
            for (int i = 0; i < up.length; i++) parts.add(new Part(x, y + i, z, up[i], true));
        }

        /** Held from the side or above. In a dead city all such things have come down. */
        void held(int x, int y, int z, BlockState s) {
            if (!worn) parts.add(new Part(x, y, z, s, false));
        }

        // ---- roofs: y 1 is the first cell over one; a tower stands on (3..10, 3..10) of the two larger ----

        void garden() {
            if (n == 14) { // two strips along the parapet
                for (int i = 3; i <= 11; i++) {
                    strip(12, i, i == 3 || i == 11, i == 5 || i == 9, Direction.SOUTH, i == 5 ? 0 : 1);
                    if (i <= 9) strip(i, 12, i == 3 || i == 9, i == 6, Direction.EAST, 2);
                }
                return;
            }
            int near = n == 12 ? 3 : 5, far = n == 12 ? 8 : 12;
            if (n == 12) bed(near, near, 0);
            bed(far, near, 1);
            bed(near, far, 2);
            bed(far, far, 3);
            if (n == 12) column(1, 1, 5, CityRooms.urnState());
        }

        private void strip(int x, int z, boolean end, boolean tree, Direction along, int which) {
            if (end) column(x, 1, z, Blocks.END_STONE_BRICKS.defaultBlockState(), CityRooms.slab(false));
            else if (tree) tree(x, z, along, which);
            else sprouts(x, z);
        }

        private void sprouts(int x, int z) {
            column(x, 1, z, ModBloom.BREATH_MOSS.get().defaultBlockState(), ModChorus.STABLE_GROVE_SPROUT.get().defaultBlockState());
        }

        /** A bed three by three, brick at its corners, a chorus plant in the middle. */
        private void bed(int x, int z, int which) {
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0) tree(x, z, rolls[which] < 0.5 ? Direction.EAST : Direction.SOUTH, which);
                    else if (dx != 0 && dz != 0) column(x + dx, 1, z + dz, Blocks.END_STONE_BRICKS.defaultBlockState());
                    else sprouts(x + dx, z + dz);
                }
        }

        /** Chorus in End Stone, an arm to each side of its top and one of them a cell higher: grown out, so it stays. A dead city's has lost its arms. */
        private void tree(int x, int z, Direction along, int which) {
            int high = 3 + (int) (rolls[which] * 3);
            BlockState stem = Blocks.CHORUS_PLANT.defaultBlockState(), flower = Blocks.CHORUS_FLOWER.defaultBlockState().setValue(ChorusFlowerBlock.AGE, ChorusFlowerBlock.DEAD_AGE);
            BlockState up = stem.setValue(PipeBlock.UP, true).setValue(PipeBlock.DOWN, true);
            column(x, 1, z, Blocks.END_STONE.defaultBlockState());
            for (int i = 1; i < high; i++) column(x, 1 + i, z, up);
            if (worn) {
                column(x, 1 + high, z, flower);
                return;
            }
            int top = 1 + high;
            column(x, top, z, link(link(stem.setValue(PipeBlock.DOWN, true), along), along.getOpposite()));
            int dx = along.getStepX(), dz = along.getStepZ();
            BlockState arm = stem.setValue(PipeBlock.UP, true);
            held(x + dx, top, z + dz, link(arm, along.getOpposite()));
            column(x + dx, top + 1, z + dz, flower);
            held(x - dx, top, z - dz, link(arm, along));
            column(x - dx, top + 1, z - dz, up, flower);
        }

        /** The plant's links don't turn with the piece: named as the world has them. */
        private BlockState link(BlockState s, Direction to) {
            return s.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(settings.getRotation().rotate(to)), true);
        }

        /** The next storey's walls, begun at one corner, and the crane with the stone that was to go on next. */
        void courses() {
            int c = n - 3;
            for (int i = 0; i < COURSE.length; i++) {
                wall(c - i, c, i, Direction.Axis.X);
                if (i > 0) wall(c, c - i, i, Direction.Axis.Z);
            }
            // over the end of one of the walls: along it on a house with a tower, across to it on one without
            boolean across = n == 12;
            int x = across ? 5 : c, z = across ? 3 : 2, dx = across ? 1 : 0, dz = 1 - dx, reach = across ? 4 : 3;
            Direction.Axis along = across ? Direction.Axis.X : Direction.Axis.Z;
            for (int y = 1; y <= (worn ? 3 : 6); y++) column(x, y, z, CityRooms.pillar(Direction.Axis.Y));
            if (worn) for (int i = 0; i < 4; i++) column(x + dx * i + dz, 1, z + dz * i + dx, CityRooms.pillar(along));
            else column(x, 7, z, CityRooms.slab(false));
            for (int i = 1; i <= reach; i++) held(x + dx * i, 6, z + dz * i, CityRooms.pillar(along));
            held(x - dx, 6, z - dz, Blocks.END_STONE_BRICKS.defaultBlockState());
            for (int y = 5; y >= 4; y--) held(x + dx * reach, y, z + dz * reach, CityRooms.chain(Direction.Axis.Y));
            held(x + dx * reach, 3, z + dz * reach, ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
            // stock
            BlockState block = Blocks.PURPUR_BLOCK.defaultBlockState();
            if (across) {
                column(3, 1, 5, block, block);
                column(3, 1, 6, block, CityRooms.slab(false));
                for (int i = 5; i <= 7; i++) column(i, 1, 6, CityRooms.pillar(Direction.Axis.X));
                column(3, 1, 7, CityRooms.urnState());
            } else {
                column(1, 1, 4, block, block);
                column(1, 1, 5, block, CityRooms.slab(false));
                for (int i = 7; i <= 9; i++) column(1, 1, i, CityRooms.pillar(Direction.Axis.Z));
            }
        }

        private void wall(int x, int z, int i, Direction.Axis along) {
            BlockState brick = Blocks.END_STONE_BRICKS.defaultBlockState(), block = Blocks.PURPUR_BLOCK.defaultBlockState();
            BlockState pane = Blocks.MAGENTA_STAINED_GLASS_PANE.defaultBlockState();
            pane = along == Direction.Axis.X ? pane.setValue(IronBarsBlock.EAST, true).setValue(IronBarsBlock.WEST, true)
                    : pane.setValue(IronBarsBlock.NORTH, true).setValue(IronBarsBlock.SOUTH, true);
            for (int y = 1; y <= COURSE[i]; y++)
                column(x, y, z, i == 0 ? CityRooms.pillar(Direction.Axis.Y) : y == 1 ? brick : i == 2 && y < 4 ? pane : block);
            if (i == 4) column(x, COURSE[i] + 1, z, CityRooms.slab(false));
        }

        /** Where a ship was tied up: a mast, its yard right at the top as a ship has it (lower down it makes a cross), a small sail to be known by, and seats that look out from under it. */
        void mast() {
            int m = n == 12 ? 5 : n == 14 ? 11 : 12, reach = n == 14 ? 2 : 3, high = worn ? 3 + (int) (rolls[0] * 3) : 8;
            for (int y = 1; y <= high; y++) column(m, y, m, CityRooms.pillar(Direction.Axis.Y));
            for (Direction d : Direction.Plane.HORIZONTAL) column(m + d.getStepX(), 1, m + d.getStepZ(), CityRooms.stairs(d.getOpposite()));
            if (worn) for (int i = -2; i <= 2; i++) column(m + i, 1, m + 2, CityRooms.pillar(Direction.Axis.X));
            else column(m, 9, m, CityRooms.rod());
            for (int s = -1; s <= 1; s += 2) {
                for (int i = 1; i <= reach; i++) held(m + s * i, 8, m, CityRooms.pillar(Direction.Axis.X));
                for (int i = 1; i < reach; i++)
                    for (int y = 7; y >= 3 + i; y--) {
                        boolean edge = y == 3 + i;
                        held(m + s * i, y, m, (edge ? Blocks.WHITE_STAINED_GLASS_PANE : Blocks.PINK_STAINED_GLASS_PANE).defaultBlockState()
                                .setValue(s > 0 ? IronBarsBlock.WEST : IronBarsBlock.EAST, true).setValue(s > 0 ? IronBarsBlock.EAST : IronBarsBlock.WEST, i < reach - 1 && y > 4));
                    }
                held(m + s * reach, 7, m, CityRooms.chain(Direction.Axis.Y));
                held(m + s * reach, 6, m, CityRooms.rod().setValue(EndRodBlock.FACING, Direction.DOWN));
            }
            if (n == 12) {
                for (int x = 3; x <= 8; x++) if (x != 5) column(x, 1, 9, CityRooms.stairs(Direction.NORTH));
                column(2, 1, 9, CityRooms.urnState());
                column(9, 1, 6, CityRooms.mat(), CityRooms.mat());
                column(9, 1, 7, CityRooms.mat());
                column(9, 1, 3, CityRooms.urnState());
            } else {
                for (int x = 3; x <= 7; x++) if (x != 5) column(x, 1, n - 3, CityRooms.stairs(Direction.NORTH));
                column(n - 3, 1, 4, CityRooms.mat(), CityRooms.mat());
                column(n - 3, 1, 5, CityRooms.mat());
                column(n - 3, 1, 7, CityRooms.urnState());
            }
        }

        // ---- a stretch of bridge: rails on x 0 and 4 at y 2, one walks between them ----

        void bridge(boolean arch) {
            for (int x = 0; x <= 4; x += 4) {
                if (!arch) {
                    // begun and never closed: one side two courses up, the other one, a slab laid over it
                    boolean tall = x == 0 == rolls[0] < 0.5;
                    column(x, 3, 2, CityRooms.pillar(Direction.Axis.Y), tall ? CityRooms.pillar(Direction.Axis.Y) : CityRooms.slab(false));
                    continue;
                }
                column(x, 3, 2, CityRooms.pillar(Direction.Axis.Y), CityRooms.pillar(Direction.Axis.Y));
                if (!worn) column(x, 5, 2, Blocks.PURPUR_BLOCK.defaultBlockState(), CityRooms.slab(false));
                held(x == 0 ? 1 : 3, 5, 2, CityRooms.stairs(x == 0 ? Direction.WEST : Direction.EAST).setValue(StairBlock.HALF, Half.TOP));
            }
            if (!arch || worn) return;
            held(2, 5, 2, Blocks.PURPUR_BLOCK.defaultBlockState());
            column(2, 6, 2, CityRooms.rod());
        }
    }
}
