package io.github.rowena151.endoverhaul.structure;

import static io.github.rowena151.endoverhaul.structure.SpireBlueprint.OX;
import static io.github.rowena151.endoverhaul.structure.SpireBlueprint.OZ;
import static io.github.rowena151.endoverhaul.structure.SpireBlueprint.U0;
import static io.github.rowena151.endoverhaul.structure.SpireCanvas.*;

import io.github.rowena151.endoverhaul.dragon.ScalePileBlock;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What the First did at an Eyrie Spire for the dragon that held them (docs/23), one for each of the blueprint's variants:
 * they gathered and sorted what it shed ({@link #TENDERS}), they stood in irons before its door until some faded there
 * ({@link #HELD}), or they were still building it when it tore the tower in two ({@link #BUILDERS}). It shows in a yard
 * beside the forecourt or the tower ({@link #yard}) and in the Spire's two rooms ({@link #rooms}).
 */
public final class SpireStory {
    private SpireStory() {}

    public static final int TENDERS = 0, HELD = 1, BUILDERS = 2;
    /** The yard's size, told from the Spire outward (u) and from north to south (v). */
    public static final int DEEP = 5, LONG = 6;

    /** Where a yard lies: on the west ({@code side} -1) or the east (1), from {@code near} blocks off the Spire's axis outward, southward from {@code north}. */
    public record Spot(int side, int near, int north) {
        /** Whether column (x, z) lies in it, grown by {@code margin}. */
        public boolean holds(int x, int z, int margin) {
            int u = x * side - near, v = z - north;
            return u >= -margin && u < DEEP + margin && v >= -margin && v < LONG + margin;
        }
    }

    /** The places for a yard, the best first: beside the forecourt, else beside the tower, by its steps or farther back. */
    public static final java.util.List<Spot> SPOTS = spots();

    private static java.util.List<Spot> spots() {
        java.util.List<Spot> out = new java.util.ArrayList<>();
        int court = SpireBlueprint.COURT_HALF + 1, tower = SpireBlueprint.ROCK + 1;
        for (int side = -1; side <= 1; side += 2) out.add(new Spot(side, court, -14));
        for (int z = -8; z <= 0; z += 2) for (int side = -1; side <= 1; side += 2) out.add(new Spot(side, tower, z));
        return java.util.List.copyOf(out);
    }

    private static final Map<Integer, Map<Long, BlockState>> YARDS = new ConcurrentHashMap<>();

    /** The yard of a variant at a spot; keys as in the blueprint, shared and read-only. */
    public static Map<Long, BlockState> yard(int variant, Spot at) {
        return YARDS.computeIfAbsent(variant * SPOTS.size() + SPOTS.indexOf(at), k -> new Yard(new SpireCanvas(401 + variant, variant), at).lay(variant));
    }

    /** The first spot where none of the landing's halves (x, z pairs) has its shrine; null where they leave no room. */
    @javax.annotation.Nullable
    public static Spot spot(int[] halves) {
        for (Spot s : SPOTS) {
            boolean free = true;
            for (int i = 0; i + 1 < halves.length; i += 2) free &= !s.holds(halves[i], halves[i + 1], EyrieShrine.R + 1);
            if (free) return s;
        }
        return null;
    }

    private static BlockState scales(int layers) {
        return SpireCanvas.scales().setValue(ScalePileBlock.LAYERS, layers);
    }

    private static BlockState urn() {
        return ModEndStone.FIRST_URN.get().defaultBlockState();
    }

    private static BlockState chain(Direction.Axis axis) {
        return Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, axis);
    }

    private static BlockState vein() {
        return Blocks.SCULK_VEIN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(Direction.DOWN), true);
    }

    /** One yard being drawn. */
    private record Yard(SpireCanvas b, Spot at) {
        private void put(BlockState s, int u, int y, int v) {
            b.put(s, (at.near + u) * at.side, y, at.north + v);
        }

        private Direction out() {
            return at.side > 0 ? Direction.EAST : Direction.WEST;
        }

        Map<Long, BlockState> lay(int variant) {
            for (int u = 0; u < DEEP; u++)
                for (int v = 0; v < LONG; v++) {
                    boolean rim = u == DEEP - 1 || v == 0 || v == LONG - 1;
                    double k = b.at(u, 0, v, 71);
                    put(rim ? slateBricks() : k < .25 ? crackedBricks() : esb(), u, -1, v);
                }
            switch (variant) {
                case TENDERS -> tenders();
                case HELD -> held();
                default -> builders();
            }
            return Collections.unmodifiableMap(b.s);
        }

        /** What it shed, laid out in rows by size; the best of it on stands at the back, with an urn between. */
        private void tenders() {
            for (int v = 1; v <= 4; v++) {
                put(polishedSlate(), 1, -1, v);
                put(polishedSlate(), 2, -1, v);
                put(scales(Math.min(3, v)), 1, 0, v);
                if (v < 4) put(scales(4 - v), 2, 0, v);
            }
            for (int v = 1; v <= 4; v++) {
                put(v % 2 == 1 ? carvedBricks() : esb(), 4, 0, v);
                put(v == 1 ? SpireCanvas.scales().setValue(ScalePileBlock.LAYERS, 3) : v == 3 ? crystal() : v == 2 ? urn() : esbSlab(false), 4, 1, v);
            }
            lampPost(4, 5);
            lampPost(4, 0);
        }

        /** Three posts, an iron at each and a mark worn in the paving before it; one chain is broken, and one of them never left. */
        private void held() {
            for (int i = 0; i < 3; i++) {
                int v = 2 * i;
                boolean faded = i == 1, broken = i == 2;
                put(carvedBricks(), 4, 0, v);
                put(slateWall(), 4, 1, v);
                put(slateWall(), 4, 2, v);
                if (!broken) put(slateBrickSlab(false), 4, 3, v);
                put(chain(Direction.Axis.X), 3, 0, v);
                if (!broken) put(chain(Direction.Axis.X), 2, 0, v);
                put(faded ? Blocks.SCULK.defaultBlockState() : polishedSlate(), 1, -1, v);
                if (faded) {
                    put(Blocks.SCULK.defaultBlockState(), 1, -1, v + 1);
                    put(Blocks.SCULK.defaultBlockState(), 0, -1, v);
                    put(vein(), 2, 0, v + 1);
                    put(vein(), 0, 0, v + 1);
                    put(vein(), 1, 0, v - 1);
                }
            }
            put(scorchedBricks(), 0, -1, 4);
            put(scorchedBricks(), 0, -1, 5);
            put(scorchedBricks(), 1, -1, 5);
        }

        /** Stone for the horn: courses stacked, drums of pillar on the ground, and a curve of it set out on the paving to be cut to. */
        private void builders() {
            int[] curve = {1, 1, 2, 2, 3};
            for (int v = 0; v < curve.length; v++) put(tiles(), curve[v], -1, v);
            for (int v = 1; v <= 4; v++) {
                put(v == 1 ? crumbledPillar().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.Z) : pillar(Direction.Axis.Z), 4, 0, v);
                if (v > 2) put(pillar(Direction.Axis.Z), 4, 1, v);
            }
            put(purpur(), 0, 0, 4);
            put(purpur(), 0, 1, 4);
            put(slab(false), 0, 2, 4);
            put(purpur(), 0, 0, 5);
            put(purpur(), 0, 1, 5);
            put(purpur(), 1, 0, 5);
            put(slab(false), 1, 1, 5);
            // a stair of the horn, cut and tried against its neighbour
            put(stairs(out(), false), 2, 0, 0);
            put(purpur(), 3, 0, 0);
            put(stairs(out(), false), 3, 1, 0);
        }

        private void lampPost(int u, int v) {
            put(slateBricks(), u, 0, v);
            put(slateWall(), u, 1, v);
            put(rod(Direction.UP), u, 2, v);
        }
    }

    /** The forecourt's pylon that the builders never finished: three courses, and the next ones on the ground beside it. */
    static void pylon(SpireCanvas b) {
        if (b.variant != BUILDERS) return;
        int x = -4, z = -12;
        for (int y = 4; y <= 8; y++) b.del(x, y, z);
        for (int y = 4; y <= 6; y++) b.del(x + 1, y, z);
        b.put(esbSlab(false), x, 4, z);
        b.put(esb(), x + 1, 0, -10);
        b.put(esb(), x + 1, 1, -10);
        b.put(crying(), x + 1, 0, -9);
        b.put(esbSlab(false), x + 1, 1, -9);
    }

    /** The lower room, off its stair and its way in, and the room under the horn. */
    static void rooms(SpireCanvas b) {
        int up = U0 + 1;
        switch (b.variant) {
            case TENDERS -> { // where the scales were kept: the last of them on a shelf, urns for the rest
                b.put(scales(3), -1, 4, 2);
                b.put(polishedSlate(), 2, 4, 1);
                b.put(urn(), 2, 5, 1);
                b.put(polishedSlateSlab(false), 2, 4, 0);
                b.put(scales(2), -2, 4, 0);
                b.put(urn(), OX + 2, up, OZ + 1);
                b.put(scales(3), OX - 1, up, OZ - 1);
                b.put(scales(2), OX, up, OZ - 2);
            }
            case HELD -> { // two places to stand, an iron over each; above, a seat turned to the perch
                for (int x : new int[] {-2, 2}) {
                    int z = x < 0 ? 0 : 1;
                    b.put(x < 0 ? Blocks.SCULK.defaultBlockState() : carvedBricks(), x, 3, z);
                    b.del(x, 4, z);
                    for (int y = 6; y <= 8; y++) if (!b.has(x, y, z)) b.put(SpireCanvas.chain(), x, y, z);
                }
                b.put(vein(), -2, 4, 0);
                b.put(polishedSlateStairs(Direction.NORTH, false), OX, up, OZ - 2);
                b.put(polishedSlateSlab(false), OX - 1, up, OZ - 2);
                b.put(chain(Direction.Axis.X), OX - 1, up, OZ - 1);
            }
            default -> { // stock for the wall that never went up, and above it drums for the horn
                b.put(purpur(), 2, 4, 1);
                b.put(purpur(), 2, 5, 1);
                b.put(slab(false), 2, 6, 1);
                b.put(purpur(), 2, 4, 0);
                b.put(pillar(Direction.Axis.Z), -2, 4, 0);
                b.put(pillar(Direction.Axis.Z), OX + 2, up, OZ + 1);
                b.put(pillar(Direction.Axis.Z), OX + 2, up, OZ);
                b.put(purpur(), OX, up, OZ - 2);
                b.put(slab(false), OX, up + 1, OZ - 2);
                b.put(slab(false), OX - 1, up, OZ - 2);
            }
        }
    }
}
