package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.block.LatticePortalBlock;
import io.github.rowena151.endoverhaul.registry.ModLattice;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * A Lattice Gate island: a deep, ragged end stone island, a court of rings (void slate, end stone bricks, purpur) with
 * an avenue through the gate, and a crying obsidian frame holding a 2×3 portal (origin = the portal's lower-left block
 * on the floor's level; the floor is one below). Ochre froglights crown the frame: gates are amber in the sky. Round
 * the frame, one of {@link LatticeGateForms}'s forms. Gates saved before the forms keep their first build
 * ({@link LatticeGateLegacy}) so a half-generated one never splices two designs.
 */
public class LatticeGatePiece extends BuildPiece {
    static final int R = 9;
    /** With a First village: its well stands this far along the portal's plane from the portal, on an island of radius {@link #RV}. */
    public static final int VILLAGE_OFFSET = 17, RV = 18;
    /** How far the island hangs below its floor at its deepest. */
    private static final int DEPTH = 15;
    /** Air cleared over the court, room for the arch's crown. */
    private static final int HEADROOM = 8;
    private final boolean spansX;
    /** Whether a First village shares the island (the village itself is its own piece). */
    private final boolean village;
    /** Built before the forms: the old island, court and camp. */
    private final boolean legacy;
    /** A henge built as trilithons ({@link LatticeGateHenge}); saved before them, it keeps its ring of single stones. */
    private final boolean henge2;
    /** A dead gate (1.0.0): the ruin form, its frame broken and unlit, no portal. */
    private final boolean ruinOnly;

    public LatticeGatePiece(BlockPos portal, long seed, boolean spansX) {
        super(ModLattice.GATE_PIECE.get(), portal, seed, box(portal, spansX, false));
        this.spansX = spansX;
        this.village = false;
        this.legacy = false;
        this.henge2 = true;
        this.ruinOnly = true;
    }

    private static BoundingBox box(BlockPos portal, boolean spansX, boolean village) {
        int aMax = village ? VILLAGE_OFFSET + RV + 1 : R + 2, cR = village ? RV + 1 : R + 1;
        return spansX ? new BoundingBox(portal.getX() - R - 1, portal.getY() - DEPTH - 2, portal.getZ() - cR, portal.getX() + aMax, portal.getY() + HEADROOM, portal.getZ() + cR)
                : new BoundingBox(portal.getX() - cR, portal.getY() - DEPTH - 2, portal.getZ() - R - 1, portal.getX() + cR, portal.getY() + HEADROOM, portal.getZ() + aMax);
    }

    /** The well of the gate's village: along the portal's plane, its surface level with the gate's floor. */
    public static BlockPos villageCentre(BlockPos portal, boolean spansX) {
        return spansX ? portal.offset(VILLAGE_OFFSET, -1, 0) : portal.offset(0, -1, VILLAGE_OFFSET);
    }

    public LatticeGatePiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModLattice.GATE_PIECE.get(), tag);
        this.spansX = tag.getBoolean("spansX");
        this.village = tag.getBoolean("village");
        this.legacy = !tag.contains("forms");
        this.henge2 = tag.getBoolean("henge2");
        this.ruinOnly = tag.getBoolean("ruinOnly");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putBoolean("spansX", spansX);
        tag.putBoolean("village", village);
        if (!legacy) tag.putBoolean("forms", true);
        if (henge2) tag.putBoolean("henge2", true);
        if (ruinOnly) tag.putBoolean("ruinOnly", true);
    }

    boolean spansX() {
        return spansX;
    }

    boolean village() {
        return village;
    }

    boolean henge2() {
        return henge2;
    }

    /**
     * The gate's form ({@link LatticeGateForms}: 0 arch, 1 henge, 2 ruin). Since 1.0.0 every new gate is a ruin: the
     * Lattice Gates are dead, and the First travel by their wells (a gate saved earlier keeps its form).
     */
    public int form() {
        return ruinOnly ? LatticeGateForms.RUIN : (int) (rand(7) * LatticeGateForms.FORMS);
    }

    /** Built since 1.0.0: a ruin with a broken, dark frame and no portal. */
    public boolean ruinOnly() {
        return ruinOnly;
    }

    /** Whether the gate's own island has ground under (a, c): inside its ragged rim (whole where it joins a village's ground). */
    boolean onIsland(int a, int c) {
        int bucket = Math.floorMod((int) Math.floor(Math.atan2(c, a - 0.5) / (2 * Math.PI) * 22), 22);
        double rim = village && a > 0 ? 0 : rand(5100 + bucket) * 1.6;
        return Math.hypot(a - 0.5, c) + rim <= R + 0.5;
    }

    /** Offset along the portal's plane (a) and across it (c) to piece-relative x, z. */
    int[] xz(int a, int c) {
        return spansX ? new int[] {a, c} : new int[] {c, a};
    }

    void put(int a, int y, int c, BlockState s) {
        int[] p = xz(a, c);
        set(p[0], y, p[1], s);
    }

    /** The horizontal direction of a step {@code da} along the plane or {@code dc} across it. */
    Direction dir(int da, int dc) {
        int[] p = xz(da, dc);
        return p[0] > 0 ? Direction.EAST : p[0] < 0 ? Direction.WEST : p[1] > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    /** The block axis of a line across the plane ({@code alongC}) or along it. */
    Direction.Axis axis(boolean alongC) {
        return spansX == alongC ? Direction.Axis.Z : Direction.Axis.X;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        begin(level, box);
        if (legacy) {
            LatticeGateLegacy.build(this);
            return;
        }
        int form = form();
        // The island, centred on the portal's middle: a ragged rim (whole where it joins a village's ground), a court
        // of rings and an avenue on top, hanging deep below with a few spurs.
        for (int a = -R - 1; a <= R + 2; a++)
            for (int c = -R - 1; c <= R + 1; c++) {
                double r = Math.hypot(a - 0.5, c);
                if (!onIsland(a, c)) continue;
                double t = Math.max(0, 1 - r / (R + 0.5));
                int depth = 1 + (int) Math.round((DEPTH - 3) * Math.pow(t, 0.8) + rand(a * 41 + c) * 2);
                if (r < R - 2.5 && rand(a * 59 + c * 31 + 6000) < 0.07) depth += 3 + (int) (rand(a * 61 + c * 3 + 6100) * 4);
                depth = Math.min(DEPTH, depth);
                for (int y = -1 - depth; y <= -2; y++) put(a, y, c, LatticeGateForms.under(this, a, y, c));
                put(a, -1, c, LatticeGateForms.floor(this, form, a, c, r));
                for (int y = 0; y <= HEADROOM; y++) put(a, y, c, Blocks.AIR.defaultBlockState());
            }
        // The village's ground: a wider disc along the plane, joined to the gate's, its top an end stone floor at the same level.
        if (village)
            for (int a = VILLAGE_OFFSET - RV; a <= VILLAGE_OFFSET + RV; a++)
                for (int c = -RV; c <= RV; c++) {
                    double r = Math.hypot(a - VILLAGE_OFFSET, c);
                    if (r > RV) continue;
                    if (Math.hypot(a - 0.5, c) <= R + 0.5) continue; // the gate's own disc
                    int depth = Math.min(9, 1 + (int) Math.round(8 * (1 - r / RV) + rand(a * 43 + c * 7 + 5000) * 1.5));
                    for (int y = -1 - depth; y <= -1; y++) put(a, y, c, Blocks.END_STONE.defaultBlockState());
                    for (int y = 0; y <= 5; y++) put(a, y, c, Blocks.AIR.defaultBlockState());
                }
        LatticeGateForms.build(this, form);
        if (ruinOnly) brokenFrame();
        else frame();
        if (form != LatticeGateForms.HENGE && !ruinOnly) campStones();
        sculk();
    }

    /** The crying obsidian frame, its ochre crown and the portal: nothing but frame in the plane beside a portal block. */
    private void frame() {
        BlockState frame = Blocks.CRYING_OBSIDIAN.defaultBlockState();
        for (int a = -1; a <= 2; a++) {
            put(a, -1, 0, frame);
            put(a, 3, 0, frame);
        }
        for (int y = 0; y <= 2; y++) {
            put(-1, y, 0, frame);
            put(2, y, 0, frame);
        }
        put(-1, 4, 0, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
        put(2, 4, 0, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
        BlockState portal = ModLattice.LATTICE_PORTAL.get().defaultBlockState()
                .setValue(LatticePortalBlock.AXIS, spansX ? Direction.Axis.X : Direction.Axis.Z);
        for (int a = 0; a <= 1; a++)
            for (int y = 0; y <= 2; y++) put(a, y, 0, portal);
    }

    /**
     * A dead gate's frame: the crying obsidian gone dull (plain obsidian), its lintel fallen, one jamb broken off part
     * way, nothing lit and no portal; a few blocks of it lie on the floor where they fell. Nothing here takes anyone
     * anywhere.
     */
    private void brokenFrame() {
        BlockState frame = Blocks.OBSIDIAN.defaultBlockState();
        for (int a = -1; a <= 2; a++) put(a, -1, 0, frame);
        int broken = rand(80) < 0.5 ? -1 : 2, whole = broken == -1 ? 2 : -1;
        int left = 1 + (int) (rand(81) * 2); // the broken jamb stands 1 or 2 high
        for (int y = 0; y <= 2; y++) put(whole, y, 0, y == 2 && rand(82) < 0.5 ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : frame);
        for (int y = 0; y < left; y++) put(broken, y, 0, frame);
        for (int a = 0; a <= 1; a++)
            for (int y = 0; y <= 3; y++) put(a, y, 0, Blocks.AIR.defaultBlockState());
        // The fallen lintel, in front of the frame and off the way through.
        int side = rand(83) < 0.5 ? -1 : 1;
        put(broken + (broken < 0 ? -1 : 1), 0, side * 2, frame);
        put(broken + (broken < 0 ? -1 : 1), 0, side * 3, Blocks.CRYING_OBSIDIAN.defaultBlockState());
    }

    /**
     * A First camp: the First come to the gates (Rowen: Lattice Gates by their villages and camps). Two standing stones
     * either side of the way through, each with a light to find the camp by.
     */
    private void campStones() {
        for (int side = -1; side <= 1; side += 2) {
            int h = 2 + (int) (rand(60 + side) * 2), a = side < 0 ? -2 : 3, c = side * 6;
            for (int y = 0; y < h; y++) put(a, y, c, (y == h - 1 && rand(70 + side) < 0.5 ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN).defaultBlockState());
            put(a, h, c, LatticeGateForms.rod(Direction.UP));
            put(a, -1, c + (side < 0 ? 1 : -1), Blocks.SCULK.defaultBlockState());
        }
    }

    /** Sculk where the First wait, never on the frame or the way through (arrivals stand at c 3). */
    private void sculk() {
        BlockState vein = Blocks.SCULK_VEIN.defaultBlockState().setValue(net.minecraft.world.level.block.MultifaceBlock.getFaceProperty(Direction.DOWN), true);
        for (int i = 0; i < 18; i++) {
            double ang = rand(100 + i) * Math.PI * 2, d = 2.5 + rand(200 + i) * 5.5;
            int a = (int) Math.round(0.5 + Math.cos(ang) * d), c = (int) Math.round(Math.sin(ang) * d);
            if (LatticeGateForms.onWay(a, c) || a >= -4 && a <= 5 && Math.abs(c) <= 1) continue;
            if (Math.hypot(a - 0.5, c) > R - 1.5) continue;
            int[] p = xz(a, c);
            if (!inClip(p[0], 0, p[1]) || !level().getBlockState(at(p[0], 0, p[1])).isAir()) continue;
            if (rand(300 + i) < 0.3) put(a, -1, c, Blocks.SCULK.defaultBlockState());
            else put(a, 0, c, vein);
        }
    }
}
