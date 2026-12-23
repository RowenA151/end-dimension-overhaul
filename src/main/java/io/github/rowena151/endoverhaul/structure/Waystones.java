package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.first.Cairns;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModLith;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * What stands round an extra Rift Gate's near half, by who raised it and for what (docs/23, "Waystones"):
 * <ul>
 * <li>the <b>way out</b> ({@link #wayOut}): the Overworld's builders' stage for the parties they sent to the trial grounds, a tall
 * arch over the gate with its lamps hung either side, and a stone set up for every party that went;</li>
 * <li>the <b>Keeper's stand</b> ({@link #keeperStand}): the niche a Threshold Keeper was chained in until its post was ready.
 * It broke out, or was let out, and went through; its chain lies the way it dragged it;</li>
 * <li>the <b>First's ring</b> ({@link #firstRing}): a well's rim laid round a door that leads to one, under bent ribs.</li>
 * </ul>
 * Everything is told in a frame of its own: {@code a} to the right of the way the gate leads, {@code f} forward along it. The
 * ground is read only in the column being laid, so any chunk may be built first.
 */
final class Waystones {
    /** How far a waystone reaches from its gate, its steps included; neighbours on the default ring stand 11 apart. */
    static final int REACH = 5;
    /** The highest block over the floor, and how deep the footing may go. */
    static final int TOP = 10, FOOTING = 12;
    private static final int STAGE = 3;
    private static final ResourceKey<LootTable> URN = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("pots/waystone"));
    private static final BlockState AIR = Blocks.AIR.defaultBlockState(), END_STONE = Blocks.END_STONE.defaultBlockState(),
            BRICK = Blocks.END_STONE_BRICKS.defaultBlockState();

    private final BuildPiece piece;
    private final Direction ahead, right;

    Waystones(BuildPiece piece, Direction ahead) {
        this.piece = piece;
        this.ahead = ahead;
        this.right = ahead.getClockWise();
    }

    private int x(int a, int f) {
        return ahead.getStepX() * f + right.getStepX() * a;
    }

    private int z(int a, int f) {
        return ahead.getStepZ() * f + right.getStepZ() * a;
    }

    private void set(int a, int y, int f, BlockState s) {
        piece.set(x(a, f), y, z(a, f), s);
    }

    private void foot(int a, int y, int f) {
        piece.foundation(x(a, f), y, z(a, f), END_STONE, FOOTING);
    }

    private double rand(int salt) {
        return piece.rand(salt);
    }

    private static BlockState stairs(Block block, Direction facing, boolean top) {
        return block.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }

    private static BlockState slab(Block block) {
        return block.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
    }

    private static BlockState rod(Direction facing) {
        return Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, facing);
    }

    private static BlockState chain(Direction.Axis axis) {
        return Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, axis);
    }

    /** End Stone Brick, here and there cracked or grown over. */
    private BlockState worn(int a, int y, int f) {
        double r = rand(400 + (a + 8) * 289 + (y + 8) * 17 + f);
        return r < 0.12 ? ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState() : r < 0.18 ? ModEndStone.MOSSY_END_STONE_BRICKS.get().defaultBlockState() : BRICK;
    }

    /** The first solid block at column (a, f) from a little over the floor down, or {@code Integer.MIN_VALUE}. */
    private int ground(int a, int f) {
        for (int y = 3; y >= -FOOTING; y--) if (piece.solid(x(a, f), y, z(a, f))) return y;
        return Integer.MIN_VALUE;
    }

    /** Steps down to the ground on the side a traveller comes from, where the floor stands over it. */
    private void steps() {
        for (int a = -1; a <= 1; a++)
            for (int k = 0; k < REACH - STAGE; k++) {
                int f = -STAGE - 1 - k, top = ground(a, f);
                if (top >= -k) continue;
                foot(a, -k - 1, f);
                set(a, -k, f, stairs(Blocks.END_STONE_BRICK_STAIRS, ahead, false));
            }
    }

    /** The builders' stage: 7x7 on a footing, a dark border round the gate's own stone, the room over it cleared. */
    private void stage(BlockState border, boolean corners) {
        for (int a = -STAGE; a <= STAGE; a++)
            for (int f = -STAGE; f <= STAGE; f++) {
                int ring = Math.max(Math.abs(a), Math.abs(f));
                if (!corners && Math.abs(a) == STAGE && Math.abs(f) == STAGE) continue;
                foot(a, -1, f);
                set(a, 0, f, ring == 2 ? border : ring == 0 ? ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState() : worn(a, 0, f));
                for (int y = 1; y <= TOP; y++) set(a, y, f, AIR);
            }
        steps();
    }

    private void bud() {
        set(0, 1, 0, ModShelf.SMALL_SHELF_CRYSTAL_BUD.get().defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP));
    }

    /** Now and then an urn, with what it takes to throw oneself on. */
    private void urn(int a, int f) {
        int x = x(a, f), z = z(a, f);
        if (!piece.inClip(x, 1, z) || rand(301) >= EndOverhaulConfig.waystoneUrnChance()) return;
        BlockPos at = piece.at(x, 1, z);
        set(a, 1, f, ModEndStone.FIRST_URN.get().defaultBlockState());
        RandomizableContainer.setBlockEntityLootTable(piece.level(), RandomSource.create(piece.seed ^ at.asLong()), at, URN);
    }

    /**
     * The builders' way out: two buttressed piers carry a lintel over the gate, a lamp hung inside each and one on each crown.
     * By {@code riftExtras.waystoneRuinShare} the lintel has dropped out, or one pier has snapped and lies on the stage.
     */
    void wayOut(BlockState lamp) {
        BlockState dark = ModGround.VOID_SLATE_BRICKS.get().defaultBlockState(), chiselled = ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState();
        stage(dark, false);
        boolean ruin = rand(302) < EndOverhaulConfig.waystoneRuinShare();
        int snapped = !ruin || rand(303) < 0.5 ? 0 : rand(304) < 0.5 ? -1 : 1;
        for (int s = -1; s <= 1; s += 2) {
            Direction in = s > 0 ? right.getOpposite() : right;
            int height = s == snapped ? 4 : 7;
            for (int f = -1; f <= 1; f++) {
                set(3 * s, 1, f, dark);
                set(3 * s, 2, f, worn(3 * s, 2, f));
            }
            set(3 * s, 3, -1, stairs(Blocks.END_STONE_BRICK_STAIRS, ahead, false));
            set(3 * s, 3, 1, stairs(Blocks.END_STONE_BRICK_STAIRS, ahead.getOpposite(), false));
            // The buttress on the outside.
            foot(4 * s, -1, 0);
            for (int y = 0; y <= 3; y++) set(4 * s, y, 0, y == 1 ? dark : worn(4 * s, y, 0));
            set(4 * s, 4, 0, stairs(Blocks.END_STONE_BRICK_STAIRS, in, false));
            for (int y = 3; y <= height; y++) set(3 * s, y, 0, y == 6 ? chiselled : worn(3 * s, y, 0));
            if (s == snapped) {
                // Its head lies where it came down, both its lamps still burning beside it.
                set(3 * s, 5, 0, slab(Blocks.END_STONE_BRICK_SLAB));
                set(s, 1, 2, chiselled);
                set(2 * s, 1, 2, stairs(Blocks.END_STONE_BRICK_STAIRS, in, false));
                set(0, 1, 2, slab(Blocks.END_STONE_BRICK_SLAB));
                set(2 * s, 1, -2, lamp);
                set(3 * s, 1, 2, lamp);
                continue;
            }
            set(2 * s, 7, 0, stairs(Blocks.END_STONE_BRICK_STAIRS, in.getOpposite(), true));
            set(3 * s, 8, 0, BRICK);
            set(2 * s, 8, 0, BRICK);
            set(3 * s, 9, 0, lamp);
            set(2 * s, 6, 0, chain(Direction.Axis.Y));
            set(2 * s, 5, 0, lamp);
        }
        if (!ruin) {
            for (int a = -1; a <= 1; a++) {
                set(a, 8, 0, a == 0 ? chiselled : BRICK);
                set(a, 9, 0, slab(Blocks.END_STONE_BRICK_SLAB));
            }
        } else if (snapped == 0) {
            set(-1, 1, -2, chiselled);
            set(1, 1, 2, stairs(Blocks.END_STONE_BRICK_STAIRS, ahead, false));
            set(-1, 1, 2, slab(Blocks.END_STONE_BRICK_SLAB));
        }
        // The lit post on the side it leads to.
        set(0, 1, 3, BRICK);
        set(0, 2, 3, Blocks.END_STONE_BRICK_WALL.defaultBlockState());
        set(0, 3, 3, lamp);
        // A stone for each party that went out, along the front edge.
        for (int i = 0; i < 4; i++) {
            int a = i < 2 ? -2 + i : i - 1;
            if (rand(310 + i) < 0.6) set(a, 1, 3, Blocks.END_STONE_BRICK_WALL.defaultBlockState());
        }
        bud();
        urn(2, -3);
    }

    /**
     * Where a Threshold Keeper stood chained until its post was ready: a wall with a niche of its size behind the gate, obsidian at the
     * corners, blue lights on them. The niche is empty; a length of its chain hangs there still, and the rest lies toward the gate.
     */
    void keeperStand() {
        BlockState chiselled = ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState(), obsidian = Blocks.OBSIDIAN.defaultBlockState(),
                lantern = Blocks.SOUL_LANTERN.defaultBlockState(), dark = ModGround.VOID_SLATE_BRICKS.get().defaultBlockState();
        stage(obsidian, true);
        for (int s = -1; s <= 1; s += 2) {
            Direction in = s > 0 ? right.getOpposite() : right;
            for (int y = 1; y <= 7; y++) set(3 * s, y, 3, y == 4 || y == 7 ? chiselled : obsidian);
            set(3 * s, 8, 3, lantern);
            for (int y = 1; y <= 6; y++) set(2 * s, y, 3, worn(2 * s, y, 3));
            set(2 * s, 7, 3, stairs(Blocks.END_STONE_BRICK_STAIRS, in, false));
            // A foot to either pillar, and a lit post at each front corner.
            set(3 * s, 1, 2, stairs(Blocks.END_STONE_BRICK_STAIRS, ahead, false));
            set(3 * s, 1, -3, chiselled);
            set(3 * s, 2, -3, Blocks.END_STONE_BRICK_WALL.defaultBlockState());
            set(3 * s, 3, -3, lantern);
        }
        for (int a = -2; a <= 2; a++) {
            foot(a, -1, 4);
            for (int y = 0; y <= 6; y++) set(a, y, 4, Math.abs(a) == 2 || y > 4 ? worn(a, y, 4) : dark);
            set(a, 7, 4, slab(Blocks.END_STONE_BRICK_SLAB));
        }
        for (int a = -1; a <= 1; a++) {
            // The niche's back, shored up from behind.
            foot(a, -1, 5);
            for (int y = 0; y <= 4; y++) set(a, y, 5, worn(a, y, 5));
            set(a, 5, 5, stairs(Blocks.END_STONE_BRICK_STAIRS, ahead.getOpposite(), false));
            set(a, 0, 3, obsidian);
            set(a, 5, 3, a == 0 ? BRICK : stairs(Blocks.END_STONE_BRICK_STAIRS, a > 0 ? right : right.getOpposite(), true));
            set(a, 6, 3, BRICK);
            set(a, 7, 3, a == 0 ? chiselled : BRICK);
            set(a, 8, 3, slab(Blocks.END_STONE_BRICK_SLAB));
        }
        set(0, 4, 3, lantern.setValue(LanternBlock.HANGING, true));
        // Its two chains: one still hangs whole to the wrist, the other tore off short and was dragged to the gate.
        int torn = rand(320) < 0.5 ? -1 : 1;
        for (int y = 4; y >= 2; y--) set(-torn, y, 3, chain(Direction.Axis.Y));
        set(torn, 4, 3, chain(Direction.Axis.Y));
        for (int f = 2; f >= 1; f--) set(torn, 1, f, chain(ahead.getAxis()));
        bud();
        urn(-3, -2);
    }

    /** The feet of the First's ribs, a gap left on the side a traveller comes from and one ahead for the cairn. */
    private static final int[][] RIBS = {{2, 4}, {-2, 4}, {4, -1}, {-4, -1}};

    /**
     * The First's ring: the rim of a well laid on the ground, sculk where they stood in it, and four ribs of their late
     * stone bent in over the gate, one of them sometimes broken off. Their cairn stands ahead, a rod on it lying the way to go.
     */
    void firstRing() {
        for (int a = -4; a <= 4; a++)
            for (int f = -4; f <= 4; f++) {
                double r = Math.hypot(a, f);
                if (r > 3.7) continue;
                foot(a, -1, f);
                boolean rim = r > 2.5;
                set(a, 0, f, rim ? worn(a, 0, f) : rand(700 + a * 9 + f) < 0.15 ? ModLith.WORN_END_STONE.get().defaultBlockState() : Blocks.SCULK.defaultBlockState());
                for (int y = 1; y <= TOP; y++) set(a, y, f, AIR);
                boolean open = Math.abs(a) <= 1 && f < 0;
                if (rim && !open && rand(740 + a * 9 + f) < 0.7) set(a, 1, f, slab(Blocks.END_STONE_BRICK_SLAB));
            }
        steps();
        int broken = rand(330) < EndOverhaulConfig.waystoneRuinShare() ? (int) (rand(331) * RIBS.length) : -1;
        for (int i = 0; i < RIBS.length; i++) {
            int a = RIBS[i][0], f = RIBS[i][1];
            boolean front = f == 4;
            // One step in toward the gate, and the way a stair on the rib's back climbs.
            int da = front ? 0 : -Integer.signum(a), df = front ? -1 : 0;
            Direction in = front ? ahead.getOpposite() : a > 0 ? right.getOpposite() : right;
            foot(a, -1, f);
            int whole = i == broken ? 1 + (int) (rand(332) * 2) : 3;
            for (int y = 0; y <= whole; y++) set(a, y, f, worn(a, y, f));
            if (i == broken) {
                set(a, whole + 1, f, slab(Blocks.END_STONE_BRICK_SLAB));
                set(a + da, 1, f + df, stairs(Blocks.PURPUR_STAIRS, in, false)); // what fell
                set(a + 2 * da, 1, f + 2 * df, slab(Blocks.PURPUR_SLAB));
                continue;
            }
            BlockState purpur = Blocks.PURPUR_BLOCK.defaultBlockState();
            set(a, 4, f, stairs(Blocks.END_STONE_BRICK_STAIRS, in, false));
            set(a + da, 3, f + df, stairs(Blocks.PURPUR_STAIRS, in.getOpposite(), true));
            set(a + da, 4, f + df, purpur);
            set(a + da, 5, f + df, purpur);
            set(a + da, 6, f + df, stairs(Blocks.PURPUR_STAIRS, in, false));
            set(a + 2 * da, 5, f + 2 * df, stairs(Blocks.PURPUR_STAIRS, in.getOpposite(), true));
            set(a + 2 * da, 6, f + 2 * df, purpur);
            set(a + 2 * da, 7, f + 2 * df, rod(Direction.UP));
        }
        // The cairn, stacked as the lower two of a three-high one: a two-high one's top may be a dead chorus flower, and the rod stands on stone.
        BlockPos base = piece.at(x(0, 3), 1, z(0, 3));
        for (int i = 0; i < 2; i++) set(0, 1 + i, 3, Cairns.blockFor(FirstWellSites.CAIRN, i, 3, base.getX(), base.getZ()));
        set(0, 3, 3, rod(ahead));
        bud();
        urn(-1, -3);
    }
}
