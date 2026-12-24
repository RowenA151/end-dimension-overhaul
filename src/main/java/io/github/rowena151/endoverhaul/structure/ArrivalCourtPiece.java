package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The arrival court (docs/03): beside a satellite's arrival room, the First's old landing, built from the stones of the
 * cut Lattice Gates. A ledge of its own with a ragged rim hanging below it, a court of rings (void slate, end stone
 * bricks, purpur) with an avenue running back toward the room, and one of {@link ArrivalCourtForms}'s forms over it: an
 * arch, a henge or a fallen arch. The old gate's obsidian frame lies flat in the paving where it fell, so nothing
 * stands that looks like a doorway (and no crying obsidian marks it: crying obsidian opens nothing); at the avenue's far
 * end a Wayfinder stone (obsidian, crying obsidian, an End Rod turned toward the nearest First well, or with none in
 * {@code arrivalCourt.wellSearch} toward its Eyrie) with a builders' urn at its foot. Nothing here takes anyone anywhere.
 * <p>
 * Origin: the avenue's middle at the court's centre, on the standing level (the floor is y -1). The court's frame is
 * turned by {@code turn} quarter turns, so the avenue's -c end always faces the room.
 */
public class ArrivalCourtPiece extends BuildPiece {
    static final int R = 9;
    /** How far the ledge hangs below its floor at its deepest. */
    private static final int DEPTH = 13;
    /** Air cleared over the court, room for the arch's crown. */
    private static final int HEADROOM = 12;
    /** Where the Wayfinder stone stands, on the avenue past the court's middle (away from the room). */
    static final int CAIRN_C = 6;
    public static final ResourceKey<LootTable> POT_LOOT = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("pots/arrival_court"));

    /** Quarter turns (x, z) -> (-z, x) from the court's frame (a east, c south: the room to the north) to the world's. */
    private final int turn;

    public ArrivalCourtPiece(BlockPos origin, long seed, int turn) {
        super(ModStructures.ARRIVAL_COURT_PIECE.get(), origin, seed, box(origin));
        this.turn = Math.floorMod(turn, 4);
    }

    public ArrivalCourtPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.ARRIVAL_COURT_PIECE.get(), tag);
        this.turn = Math.floorMod(tag.getInt("turn"), 4);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putInt("turn", turn);
    }

    /** The court's box: its rim, the ledge hanging under it and the arch's crown, whatever the turn. */
    static BoundingBox box(BlockPos o) {
        int r = R + 3;
        return new BoundingBox(o.getX() - r, o.getY() - DEPTH - 2, o.getZ() - r, o.getX() + r, o.getY() + HEADROOM, o.getZ() + r);
    }

    /**
     * The quarter turns that put the court on side {@code toward} of its room (the direction from the room to the court):
     * the court's frame has the room to its north (-c), so a court south of its room needs none.
     */
    public static int turnFor(Direction toward) {
        return switch (toward) {
            case WEST -> 1;
            case NORTH -> 2;
            case EAST -> 3;
            default -> 0;
        };
    }

    /** The court's origin (the avenue's middle on the standing level), for smoke checks. */
    public BlockPos originForTest() {
        return origin;
    }

    /** The piece's form, for game tests. */
    public int formForTest() {
        return form();
    }

    int form() {
        return (int) (rand(7) * ArrivalCourtForms.FORMS);
    }

    /** Whether the ledge has ground under (a, c): inside its ragged rim. */
    boolean onIsland(int a, int c) {
        int bucket = Math.floorMod((int) Math.floor(Math.atan2(c, a - 0.5) / (2 * Math.PI) * 22), 22);
        return Math.hypot(a - 0.5, c) + rand(5100 + bucket) * 1.6 <= R + 0.5;
    }

    /** Offset across the avenue (a) and along it (c) to piece-relative x, z. */
    int[] xz(int a, int c) {
        int x = a, z = c;
        for (int k = 0; k < turn; k++) {
            int t = x;
            x = -z;
            z = t;
        }
        return new int[] {x, z};
    }

    void put(int a, int y, int c, BlockState s) {
        int[] p = xz(a, c);
        set(p[0], y, p[1], s);
    }

    /** The horizontal direction of a step {@code da} across the avenue or {@code dc} along it. */
    Direction dir(int da, int dc) {
        int[] p = xz(da, dc);
        return p[0] > 0 ? Direction.EAST : p[0] < 0 ? Direction.WEST : p[1] > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    /** The block axis of a line along the avenue ({@code alongC}) or across it. */
    Direction.Axis axis(boolean alongC) {
        int[] p = alongC ? xz(0, 1) : xz(1, 0);
        return p[0] != 0 ? Direction.Axis.X : Direction.Axis.Z;
    }

    @Override
    protected void build(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        int form = form();
        // The ledge, centred on the avenue's middle: a ragged rim, the court of rings and the avenue on top, hanging
        // below with a few spurs; under its heart a foundation reaches down to the island so it never floats free.
        for (int a = -R - 1; a <= R + 2; a++)
            for (int c = -R - 1; c <= R + 1; c++) {
                double r = Math.hypot(a - 0.5, c);
                if (!onIsland(a, c)) continue;
                double t = Math.max(0, 1 - r / (R + 0.5));
                int depth = 1 + (int) Math.round((DEPTH - 3) * Math.pow(t, 0.8) + rand(a * 41 + c) * 2);
                if (r < R - 2.5 && rand(a * 59 + c * 31 + 6000) < 0.07) depth += 3 + (int) (rand(a * 61 + c * 3 + 6100) * 4);
                depth = Math.min(DEPTH, depth);
                for (int y = -1 - depth; y <= -2; y++) put(a, y, c, ArrivalCourtForms.under(this, a, y, c));
                if (r < R - 3) {
                    int[] p = xz(a, c);
                    foundation(p[0], -2 - depth, p[1], Blocks.END_STONE.defaultBlockState(), 10);
                }
                put(a, -1, c, ArrivalCourtForms.floor(this, form, a, c, r));
                for (int y = 0; y <= HEADROOM; y++) put(a, y, c, Blocks.AIR.defaultBlockState());
            }
        ArrivalCourtForms.build(this, form);
        fallenFrame();
        if (form != ArrivalCourtForms.HENGE) campStones();
        cairn();
        sculk();
    }

    /**
     * The old gate's frame, fallen flat: a ring of obsidian with void slate brick corners set into the avenue's
     * paving (a -1 to 2, c -2 to 2), void slate tiles inside it, a few blocks cracked out of line. It lies, it does not
     * stand: no one mistakes it for a doorway. No crying obsidian: it read as a gate that crying obsidian opens.
     */
    private void fallenFrame() {
        for (int a = -1; a <= 2; a++)
            for (int c = -2; c <= 2; c++) {
                boolean ring = a == -1 || a == 2 || Math.abs(c) == 2;
                boolean corner = (a == -1 || a == 2) && Math.abs(c) == 2;
                if (!ring) {
                    put(a, -1, c, ModGround.VOID_SLATE_TILES.get().defaultBlockState());
                    continue;
                }
                double n = rand(a * 13 + c * 7 + 9100);
                BlockState s = corner ? ModGround.VOID_SLATE_BRICKS.get().defaultBlockState() : n < 0.15 ? ModGround.COBBLED_VOID_SLATE.get().defaultBlockState()
                        : Blocks.OBSIDIAN.defaultBlockState();
                put(a, -1, c, s);
            }
        // One block of it heaved up out of the paving where it struck, a little off the way through.
        int side = rand(9200) < 0.5 ? -1 : 1;
        put(side < 0 ? -2 : 3, 0, side * 2, Blocks.OBSIDIAN.defaultBlockState());
    }

    /**
     * The First's standing stones either side of the way, each with a light to find the court by (the gates' old camp
     * stones): pale, a carved one under the light. No crying obsidian, so the only Wayfinder stone in the court is the cairn's.
     */
    private void campStones() {
        for (int side = -1; side <= 1; side += 2) {
            int h = 2 + (int) (rand(60 + side) * 2), a = side < 0 ? -2 : 3, c = side * 6;
            if (c == CAIRN_C) a = side < 0 ? -3 : 4; // clear of the Wayfinder stone's plinth
            for (int y = 0; y < h; y++) put(a, y, c, y == h - 1 ? io.github.rowena151.endoverhaul.registry.ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState() : ArrivalCourtForms.masonry(this, a, y, c));
            put(a, h, c, ArrivalCourtForms.rod(Direction.UP));
            put(a, -1, c + (side < 0 ? 1 : -1), Blocks.SCULK.defaultBlockState());
        }
    }

    /**
     * At the avenue's far end, a Wayfinder stone on a low plinth: obsidian, crying obsidian, and an End Rod turned at
     * world generation toward the nearest First well (seeded sites only: no chunk is read), as the First set theirs; a
     * player who sets a rod on it again turns it the same way. A builders' urn stands at its foot on the room's side.
     */
    private void cairn() {
        int c = CAIRN_C;
        BlockState slab = ModGround.POLISHED_VOID_SLATE_SLAB.get().defaultBlockState();
        for (int a = -1; a <= 2; a++)
            for (int dc = 0; dc <= 1; dc++) put(a, -1, c + dc, ModGround.POLISHED_VOID_SLATE.get().defaultBlockState());
        put(0, 0, c, ModGround.VOID_SLATE_BRICKS.get().defaultBlockState());
        put(0, 1, c, Blocks.OBSIDIAN.defaultBlockState());
        put(0, 2, c, Blocks.CRYING_OBSIDIAN.defaultBlockState());
        put(0, 3, c, ArrivalCourtForms.rod(wellward()));
        put(1, 0, c, slab);
        put(-1, 0, c, ArrivalCourtForms.stair(this, ModGround.VOID_SLATE_BRICK_STAIRS.get(), 1, 0, false));
        put(0, 0, c + 1, ArrivalCourtForms.stair(this, ModGround.VOID_SLATE_BRICK_STAIRS.get(), 0, -1, false));
        // The urn, on the room's side of the stone.
        int[] p = xz(1, c - 1);
        put(1, -1, c - 1, ModGround.POLISHED_VOID_SLATE.get().defaultBlockState());
        if (inClip(p[0], 0, p[1])) {
            BlockPos at = at(p[0], 0, p[1]);
            level().getChunk(at).removeBlockEntity(at);
            set(p[0], 0, p[1], io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get().defaultBlockState());
            net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level(), RandomSource.create(seed ^ at.asLong()), at, POT_LOOT);
        }
    }

    /**
     * Which way the Wayfinder stone's rod points: the larger axis toward the nearest First well within
     * {@code arrivalCourt.wellSearch} that no End City keeps from standing (seeded sites and placement only, near rings first); with none, toward the cluster's Eyrie, so
     * the first thing a player sees on arrival always points somewhere (never straight up).
     */
    private Direction wellward() {
        int[] p = xz(0, CAIRN_C);
        BlockPos rod = at(p[0], 3, p[1]);
        var well = EndLattice.wells(seed).nearestOutward(rod.getX(), rod.getZ(), EndOverhaulConfig.wellWayfinderRange(), EndOverhaulConfig.arrivalCourtWellSearch(),
                s -> io.github.rowena151.endoverhaul.first.Wells.stands(level().getLevel(), s));
        int dx, dz;
        if (well.isPresent()) {
            dx = well.get().x() - rod.getX();
            dz = well.get().z() - rod.getZ();
        } else {
            var l = EndLattice.forSeed(seed);
            int e = l.settings().endScale();
            var c = l.nearestCluster(rod.getX() / (double) e, rod.getZ() / (double) e);
            dx = (int) Math.round(c.centerX() * (double) e) - rod.getX();
            dz = (int) Math.round(c.centerZ() * (double) e) - rod.getZ();
        }
        return bearing(dx, dz);
    }

    /** The horizontal direction of the larger axis of (dx, dz); east for (0, 0). */
    static Direction bearing(int dx, int dz) {
        return Math.abs(dx) >= Math.abs(dz) ? (dx >= 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
    }

    /** Sculk where the First waited, never on the avenue, the fallen frame or the cairn. */
    private void sculk() {
        BlockState vein = Blocks.SCULK_VEIN.defaultBlockState().setValue(net.minecraft.world.level.block.MultifaceBlock.getFaceProperty(Direction.DOWN), true);
        for (int i = 0; i < 14; i++) {
            double ang = rand(100 + i) * Math.PI * 2, d = 3 + rand(200 + i) * 5;
            int a = (int) Math.round(0.5 + Math.cos(ang) * d), c = (int) Math.round(Math.sin(ang) * d);
            if (ArrivalCourtForms.onWay(a, c) || a >= -2 && a <= 3 && c >= CAIRN_C - 1) continue;
            if (Math.hypot(a - 0.5, c) > R - 1.5) continue;
            int[] p = xz(a, c);
            if (!inClip(p[0], 0, p[1]) || !level().getBlockState(at(p[0], 0, p[1])).isAir()) continue;
            if (rand(300 + i) < 0.3) put(a, -1, c, Blocks.SCULK.defaultBlockState());
            else put(a, 0, c, vein);
        }
    }
}
