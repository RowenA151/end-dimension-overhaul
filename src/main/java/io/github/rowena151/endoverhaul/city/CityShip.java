package io.github.rowena151.endoverhaul.city;

import io.github.rowena151.endoverhaul.moth.MothHuskBlock;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * An End Ship, fitted out by the First who sailed it (docs/23). Every one has a sail of thin glass shaped like a moth's
 * wings under a long yard, a spar and bales on deck, lamps by the stern, a cable let go under the bow, a table and
 * two places to lie in the cabin. Its hold says what this one was for: hung with the husks of the cocoons its wings came
 * out of, loaded with stone for the next city, or fitted with places for those who could not walk aboard. A wreck's sail is in
 * tatters.
 *
 * <p>In the ship template's own coordinates: bow at z 0, mast at (6, 14), deck to stand on at y 8, hold at y 3. Clear of the
 * stern deck, where a gravity lift sets one down ({@link CityLiftPiece}), of the ladder, the stairs and the vaults.
 */
public final class CityShip {
    private CityShip() {}

    /** Salts of the seed's rolls: what the hold holds, how much cable is left, a pane of the sail, a place with nothing in it. */
    private static final int CARGO = 130, CABLE = 131, TORN = 135, EMPTY = 136;
    private static final int YARD = 18, SAIL_Z = 13;
    /** How far the sail reaches to each side of the mast, from under the yard down: a pair of great wings and a small one. */
    private static final int[] WING = {5, 5, 5, 4, 2, 4, 4, 3};

    /** What a ship's hold was for. */
    public static final int HUSKS = 0, STONE = 1, PASSENGERS = 2;

    private static int cargo(double roll) {
        return roll < 0.5 ? HUSKS : roll < 0.75 ? STONE : PASSENGERS;
    }

    /** What the ship whose template lies at {@code corner} was for. */
    public static int cargo(long seed, BlockPos corner) {
        return cargo(CityState.roll(seed, corner.getX(), corner.getY(), corner.getZ(), CARGO));
    }

    static void fit(CityRooms r) {
        rig(r);
        onDeck(r);
        cabin(r);
        switch (cargo(r.room(CARGO))) {
            case HUSKS -> husks(r);
            case STONE -> stone(r);
            default -> passengers(r);
        }
        // the low end of the hold, under the cabin: what any ship carries
        r.column(4, 3, 24, CityRooms.mat(), CityRooms.mat());
        r.column(5, 3, 24, CityRooms.mat());
        r.column(4, 3, 23, CityRooms.mat());
        r.column(7, 3, 24, CityRooms.urnState());
    }

    private static void rig(CityRooms r) {
        for (int x = 1; x <= 11; x++) r.put(x, YARD, SAIL_Z, CityRooms.pillar(Direction.Axis.X), false);
        for (int i = 0; i < WING.length; i++)
            for (int dx = -WING[i]; dx <= WING[i]; dx++) {
                int y = YARD - 1 - i;
                if (r.worn && r.cell(6 + dx, y, SAIL_Z, TORN) < 0.25 + 0.08 * i) continue; // a wreck's hangs in tatters from its yard
                r.put(6 + dx, y, SAIL_Z, pane(glass(i, Math.abs(dx)), dx > -WING[i], dx < WING[i]), false);
            }
        // the sheets, from the small wings' tips down to the deck; a wreck's have parted
        if (!r.worn) for (int x = 3; x <= 9; x += 6) for (int y = 9; y >= 8; y--) r.put(x, y, SAIL_Z, CityRooms.chain(Direction.Axis.Y), false);
        // the cable that held it, let go under the bow
        int length = 3 + (int) (r.room(CABLE) * 4);
        for (int i = 0; i < length; i++) r.put(6, 6 - i, 2, CityRooms.chain(Direction.Axis.Y), false);
        for (int x : new int[]{1, 11}) r.put(x, 11, 20, CityRooms.rod(), true); // none further aft: the lift's beam may come in there
    }

    /** A wing's glass, {@code i} rows down and {@code out} from the mast: an eye on each great wing, a pale edge, and the city's own between. */
    private static Block glass(int i, int out) {
        if (i == 1 && out == 3) return Blocks.WHITE_STAINED_GLASS_PANE;
        boolean edge = out == WING[i] || i == WING.length - 1 || out > WING[i + 1];
        return edge ? Blocks.PINK_STAINED_GLASS_PANE : Blocks.MAGENTA_STAINED_GLASS_PANE;
    }

    private static BlockState pane(Block glass, boolean west, boolean east) {
        return glass.defaultBlockState().setValue(IronBarsBlock.WEST, west).setValue(IronBarsBlock.EAST, east);
    }

    /** A spare spar along one side of the deck, bales by the other. */
    private static void onDeck(CityRooms r) {
        for (int z = 13; z <= 17; z++) r.column(4, 8, z, CityRooms.pillar(Direction.Axis.Z));
        r.column(8, 8, 15, CityRooms.mat(), CityRooms.mat());
        r.column(8, 8, 16, CityRooms.mat());
        r.column(8, 8, 17, CityRooms.urnState());
    }

    private static void cabin(CityRooms r) {
        r.column(3, 6, 22, CityRooms.slab(true), CityRooms.rod());
        r.column(3, 6, 23, CityRooms.slab(true), Blocks.END_STONE_BRICK_WALL.defaultBlockState());
        r.column(3, 6, 24, CityRooms.slab(true), CityRooms.urnState());
        for (int z = 23; z <= 24; z++) r.column(9, 6, z, CityRooms.mat());
    }

    /** Where the wings came from: husk by husk down both sides, a place here and there with none. The last to open hangs at the head, untaken. */
    private static void husks(CityRooms r) {
        for (int z : new int[]{12, 14, 15, 17, 18})
            for (int x : new int[]{3, 9}) {
                if (r.cell(x, 5, z, EMPTY) < 0.15) continue;
                r.put(x, 5, z, ModUnder.MOTH_HUSK.get().defaultBlockState().setValue(MothHuskBlock.FACING, x == 3 ? Direction.EAST : Direction.WEST), false);
            }
        r.column(3, 4, 13, CityRooms.urnState());
        r.column(9, 4, 16, CityRooms.urnState());
    }

    /** Courses and drums for walls nobody met it to build, stacked two and three high down both sides. */
    private static void stone(CityRooms r) {
        BlockState block = Blocks.PURPUR_BLOCK.defaultBlockState();
        for (int z = 12; z <= 14; z++) r.column(3, 4, z, block, z == 13 ? block : CityRooms.slab(false));
        for (int z = 16; z <= 18; z++) r.column(3, 4, z, CityRooms.pillar(Direction.Axis.Z), CityRooms.pillar(Direction.Axis.Z));
        for (int z = 12; z <= 13; z++) r.column(9, 4, z, Blocks.END_STONE_BRICKS.defaultBlockState(), Blocks.END_STONE_BRICKS.defaultBlockState());
        r.column(9, 4, 14, Blocks.END_STONE_BRICKS.defaultBlockState());
        r.column(9, 4, 16, ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
        r.column(4, 3, 17, block, block);
        r.column(4, 3, 18, block);
    }

    /** Places for those who could not walk aboard, as in the city ({@link CityRooms}): a mark to stand on, a lintel, irons to hold them in a swell. */
    private static void passengers(CityRooms r) {
        for (int x : new int[]{3, 9}) {
            for (int z = 11; z <= 17; z += 2) r.column(x, 4, z, CityRooms.pillar(Direction.Axis.Y), CityRooms.pillar(Direction.Axis.Y), Blocks.PURPUR_BLOCK.defaultBlockState());
            for (int z = 12; z <= 16; z += 2) {
                r.floor(x, 3, z, ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
                boolean kept = r.cell(x, 4, z, EMPTY) < 0.3;
                if (kept) r.column(x, 4, z, CityRooms.urnState());
                r.put(x, 6, z, CityRooms.stairs(x == 3 ? Direction.WEST : Direction.EAST).setValue(StairBlock.HALF, Half.TOP), false);
                if (!kept) r.put(x, 5, z, CityRooms.chain(Direction.Axis.Y), false);
            }
        }
    }
}
