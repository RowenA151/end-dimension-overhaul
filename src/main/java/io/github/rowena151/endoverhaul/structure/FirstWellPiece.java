package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.first.Cairns;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModLith;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * A First well site: a 3x3 Void Well round its Heart (the First's portal: they rise out of it and sink back into it)
 * in a worn rim of end stone bricks with stones missing and a few left standing, a little cracked paving fraying into
 * the island, sculk where the First have stood, a handful of weathered fragments of something older (a broken wall,
 * a fallen purpur pillar, a leaning obsidian slab, a patch of old paving), and the well's starter cairns, the first
 * of them its totem ({@link Cairns#blockFor}, seeded by {@link FirstWellSites#starters}), a small worked chorus patch, a
 * few markers and worn footpaths out to everything. Where the site has no ground,
 * a small ragged islet of End Stone is raised for it. No houses, no lamps, no furniture.
 */
public class FirstWellPiece extends BuildPiece {
    public static final int R = 14;
    /** Starter cairns stand between these distances from the Heart. */
    public static final int STARTER_MIN = 5, STARTER_MAX = 9;
    /** The islet's radius and its deepest hang. */
    private static final int ISLET_R = 12, ISLET_DEPTH = 10;
    private final boolean islet;

    public FirstWellPiece(BlockPos centre, long seed, boolean islet) {
        super(ModFirst.VILLAGE_PIECE.get(), centre, seed,
                new BoundingBox(centre.getX() - R, centre.getY() - 14, centre.getZ() - R, centre.getX() + R, centre.getY() + 10, centre.getZ() + R));
        this.islet = islet;
    }

    public FirstWellPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModFirst.VILLAGE_PIECE.get(), tag);
        this.islet = tag.getBoolean("islet");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putBoolean("islet", islet);
    }

    /** The Heart's position. */
    public BlockPos heart() {
        return origin;
    }

    public boolean islet() {
        return islet;
    }

    /** The well's starter cairns (offsets from the Heart, seeded by the site). */
    public List<FirstWellSites.Starter> starters() {
        var site = new FirstWellSites.Site(0, 0, origin.getX(), origin.getZ());
        return FirstWellSites.starters(seed, site, FirstWellSites.starterCount(seed, site, EndOverhaulConfig.wellStarterCairns()), STARTER_MIN, STARTER_MAX);
    }

    /**
     * Where everything on the site stands, from the seed and the Heart's position alone (no level, so a test can ask):
     * the starter cairns, the crop patch (null only with {@code firstWells.cropPatch} off), the ruin fragments
     * ({x, z, kind, alongZ 0/1, index}) and the markers ({x, z, index}). The crop patch's spot is chosen before the
     * fragments', and falls back to a walk round its ring, so the fragments (only decoration) give way to it: on open
     * ground the patch is always there (2026-12-19: about one site in twelve had lost it to crowding).
     */
    public Layout layout() {
        List<int[]> taken = new ArrayList<>();
        for (FirstWellSites.Starter s : starters()) taken.add(new int[] {s.dx(), s.dz()});
        List<int[]> cairns = List.copyOf(taken);
        int[] patch = EndOverhaulConfig.wellCropPatch() ? freeSpot(taken, 800, 6.5, 9.5, 2) : null;
        if (patch != null) taken.add(patch);
        List<int[]> fragments = fragmentSpots(taken, patch);
        List<int[]> markers = new ArrayList<>();
        for (int i = 0; i < EndOverhaulConfig.wellGroundMarkers(); i++) {
            int[] m = freeSpot(taken, 900 + i * 50, 4.5, 10.5, 0);
            if (m == null) continue;
            taken.add(m);
            markers.add(new int[] {m[0], m[1], i});
        }
        return new Layout(cairns, patch, fragments, markers);
    }

    /** See {@link #layout()}. */
    public record Layout(List<int[]> cairns, int[] patch, List<int[]> fragments, List<int[]> markers) {}

    /**
     * The columns {x, z} (offsets from the Heart) the worn footpaths would pave on open natural ground, in order, from
     * {@link #layout()} alone. A column is only paved where the ground there is natural and open above.
     */
    public List<int[]> pathCells() {
        List<int[]> out = new ArrayList<>();
        if (EndOverhaulConfig.wellPaths()) walkPaths(layout(), (x, z, salt) -> out.add(new int[] {x, z}));
        return out;
    }

    @Override
    protected void build(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        if (islet) raiseIslet();
        well();
        apron();
        for (FirstWellSites.Starter s : starters()) cairn(s);
        Layout plan = layout();
        // Lived-in ground (2026-12-18): a lone well read as a ruin with a few stones; a worked crop patch, small
        // markers and worn footpaths out to everything make it a place the First come back to.
        for (int[] f : plan.fragments()) fragment(f[2], f[0], f[1], f[3] == 1, f[4]);
        if (plan.patch() != null) cropPatch(plan.patch()); // after the fragments: a fallen pillar never lies over a stub
        for (int[] m : plan.markers()) marker(m[0], m[1], m[2]);
        if (EndOverhaulConfig.wellPaths()) walkPaths(plan, this::pave);
        sculk(plan.cairns(), plan.patch());
    }

    /** Every footpath of the site, cell by cell: rim to each cairn, fragment, the patch and each marker, then a trail round between near neighbours. */
    private void walkPaths(Layout plan, PathCell cell) {
        List<int[]> ends = new ArrayList<>(plan.cairns());
        for (int[] f : plan.fragments()) ends.add(new int[] {f[0], f[1]});
        if (plan.patch() != null) ends.add(plan.patch());
        for (int[] m : plan.markers()) ends.add(new int[] {m[0], m[1]});
        for (int i = 0; i < ends.size(); i++) walkPath(0, 0, ends.get(i)[0], ends.get(i)[1], i, plan.patch(), cell);
        // and a trail round from each thing to its neighbour, where they are near enough to walk between
        ends.sort(java.util.Comparator.comparingDouble(e -> Math.atan2(e[1], e[0])));
        for (int i = 0; i < ends.size() && ends.size() > 2; i++) {
            int[] a = ends.get(i), b = ends.get((i + 1) % ends.size());
            if (Math.hypot(a[0] - b[0], a[1] - b[1]) <= 9) walkPath(a[0], a[1], b[0], b[1], 40 + i, plan.patch(), cell);
        }
    }

    @FunctionalInterface
    private interface PathCell {
        void at(int x, int z, int salt);
    }

    // ---- the islet ----

    /** A small ragged End Stone islet, its top level with the well's surface, hanging deepest under the well. */
    private void raiseIslet() {
        BlockState stone = Blocks.END_STONE.defaultBlockState();
        for (int x = -ISLET_R - 1; x <= ISLET_R + 1; x++)
            for (int z = -ISLET_R - 1; z <= ISLET_R + 1; z++) {
                int bucket = Math.floorMod((int) Math.floor(Math.atan2(z, x) / (2 * Math.PI) * 18), 18);
                double r = Math.hypot(x, z), rim = ISLET_R - rand(4000 + bucket) * 2.2;
                if (r > rim) continue;
                double t = 1 - r / (rim + 0.5);
                int depth = 1 + (int) Math.round((ISLET_DEPTH - 1) * Math.pow(t, 1.3) + rand(4100 + x * 31 + z) * 1.5);
                for (int y = -depth; y <= 0; y++) set(x, y, z, stone);
                for (int y = 1; y <= 4; y++) set(x, y, z, Blocks.AIR.defaultBlockState());
            }
    }

    // ---- the well ----

    /**
     * The well: the Heart in a 3x3 of Void Well over an obsidian floor, its 5x5 rim of worn bricks with some stones
     * gone (End Stone in their place) and a few broken stubs left standing on it.
     */
    private void well() {
        BlockState bricks = Blocks.END_STONE_BRICKS.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++) {
                foundation(x, -3, z, Blocks.END_STONE.defaultBlockState(), 10);
                set(x, -2, z, Blocks.END_STONE.defaultBlockState());
                for (int y = 1; y <= 4; y++) set(x, y, z, air);
            }
        fill(-1, -1, -1, 1, -1, 1, Blocks.OBSIDIAN.defaultBlockState());
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++) {
                if (Math.abs(x) <= 1 && Math.abs(z) <= 1) {
                    if (x != 0 || z != 0) set(x, 0, z, ModFirst.VOID_WELL.get().defaultBlockState());
                    continue;
                }
                set(x, -1, z, Blocks.END_STONE.defaultBlockState());
                double r = rand(100 + x * 7 + z);
                set(x, 0, z, r < 0.18 ? Blocks.END_STONE.defaultBlockState() : r < 0.45 ? ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState()
                        : r < 0.6 ? ModEndStone.MOSSY_END_STONE_BRICKS.get().defaultBlockState() : bricks);
            }
        // A few stubs of the old curb still stand on the rim's corners.
        for (int[] c : new int[][] {{2, 2}, {-2, 2}, {-2, -2}, {2, -2}}) {
            double r = rand(200 + c[0] * 3 + c[1]);
            if (r < 0.4) continue;
            set(c[0], 1, c[1], r < 0.7 ? Blocks.END_STONE_BRICK_WALL.defaultBlockState() : Blocks.PURPUR_PILLAR.defaultBlockState());
            if (r > 0.9) set(c[0], 2, c[1], Blocks.END_STONE_BRICK_WALL.defaultBlockState());
        }
        BlockPos heart = at(0, 0, 0);
        if (inClip(0, 0, 0)) {
            level().getChunk(heart).removeBlockEntity(heart); // a proto chunk keeps a stale block entity otherwise
            set(0, 0, 0, ModFirst.WELL_HEART.get().defaultBlockState());
        }
    }

    /** A worn apron round the rim: cracked paving and worn stone, fraying out into the ground within five blocks. */
    private void apron() {
        for (int x = -5; x <= 5; x++)
            for (int z = -5; z <= 5; z++) {
                if (Math.abs(x) <= 2 && Math.abs(z) <= 2) continue;
                double d = Math.hypot(x, z);
                if (d > 5.2 || rand(300 + x * 13 + z * 7) < (d - 2.5) / 3.2) continue;
                int top = surface(x, z);
                if (top < -100) continue;
                double r = rand(400 + x * 17 + z);
                set(x, top, z, r < 0.45 ? ModLith.WORN_END_STONE.get().defaultBlockState() : r < 0.7 ? ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState()
                        : r < 0.85 ? ModGround.COBBLED_VOID_SLATE.get().defaultBlockState() : Blocks.END_STONE.defaultBlockState());
                clearAbove(x, top, z, 3);
            }
    }

    // ---- the starter cairns ----

    /** A starter cairn: the bottom blocks of the stack it will grow into, on the ground at its offset. */
    private void cairn(FirstWellSites.Starter s) {
        int top = surface(s.dx(), s.dz());
        if (top < -100) return;
        BlockPos g = at(s.dx(), top, s.dz());
        if (!level().getBlockState(g).is(ModGround.END_GROUND)) set(s.dx(), top, s.dz(), Blocks.END_STONE.defaultBlockState());
        clearAbove(s.dx(), top, s.dz(), 6);
        int target = Cairns.targetHeight(s.kind()), h = Cairns.starterHeight(s);
        BlockPos base = g.above();
        for (int i = 0; i < h; i++) set(s.dx(), top + 1 + i, s.dz(), Cairns.blockFor(s.kind(), i, target, base.getX(), base.getZ()));
    }

    // ---- ruin fragments ----

    /**
     * One to {@code ruinFragments} weathered fragments out between 6 and 10 blocks, clear of the cairns, of each other
     * and of the crop patch's 5x5 (by a block's gap): {x, z, kind, alongZ 0/1, index}, added to {@code taken}.
     */
    private List<int[]> fragmentSpots(List<int[]> taken, int[] patch) {
        List<int[]> out = new ArrayList<>();
        int n = EndOverhaulConfig.wellRuinFragments();
        if (n <= 0) return out;
        int count = 1 + (int) (rand(500) * n);
        double a0 = rand(501) * Math.PI * 2;
        for (int i = 0; i < count; i++) {
            double a = a0 + (i + 0.5) * Math.PI * 2 / count + (rand(510 + i) - 0.5) * 0.5;
            double d = 6.5 + rand(520 + i) * 3.5;
            int x = (int) Math.round(Math.cos(a) * d), z = (int) Math.round(Math.sin(a) * d);
            boolean clear = patch == null || Math.abs(patch[0] - x) > 4 || Math.abs(patch[1] - z) > 4;
            for (int[] t : taken) if (Math.abs(t[0] - x) <= 2 && Math.abs(t[1] - z) <= 2) clear = false;
            if (!clear) continue;
            taken.add(new int[] {x, z});
            out.add(new int[] {x, z, (int) (rand(530 + i) * 4), Math.abs(Math.cos(a)) > Math.abs(Math.sin(a)) ? 1 : 0, i});
        }
        return out;
    }

    /** A fragment of kind 0 (a broken wall), 1 (a fallen pillar), 2 (a leaning obsidian slab) or 3 (old paving) at (x, z). */
    private void fragment(int kind, int x, int z, boolean alongZ, int i) {
        int dx = alongZ ? 0 : 1, dz = alongZ ? 1 : 0;
        switch (kind) {
            case 0 -> { // a short broken wall: bricks and purpur, highest in the middle, a slab or a stair where it broke off
                for (int k = -1; k <= 1; k++) {
                    int top = surface(x + dx * k, z + dz * k);
                    if (top < -100) continue;
                    int h = k == 0 ? 2 : (rand(600 + i * 5 + k) < 0.5 ? 1 : 0);
                    for (int y = 1; y <= h; y++)
                        set(x + dx * k, top + y, z + dz * k, rand(610 + i * 5 + k + y) < 0.3 ? Blocks.PURPUR_BLOCK.defaultBlockState()
                                : rand(620 + i * 5 + k + y) < 0.5 ? ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState() : Blocks.END_STONE_BRICKS.defaultBlockState());
                    if (h < 2 && rand(630 + i * 5 + k) < 0.6)
                        set(x + dx * k, top + h + 1, z + dz * k, h == 0 ? Blocks.END_STONE_BRICK_SLAB.defaultBlockState()
                                : Blocks.END_STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.fromDelta(dx * -k, 0, dz * -k) == null ? Direction.NORTH
                                        : Direction.fromDelta(dx * -k, 0, dz * -k)));
                }
            }
            case 1 -> { // a purpur pillar lying where it fell, its base still upright
                int top = surface(x, z);
                if (top < -100) return;
                set(x, top + 1, z, Blocks.PURPUR_PILLAR.defaultBlockState());
                int len = 2 + (int) (rand(640 + i) * 2);
                for (int k = 1; k <= len; k++) {
                    int t = surface(x + dx * k, z + dz * k);
                    if (t < -100 || Math.abs(t - top) > 1) break;
                    set(x + dx * k, t + 1, z + dz * k, Blocks.PURPUR_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, alongZ ? Direction.Axis.Z : Direction.Axis.X));
                }
            }
            case 2 -> { // an obsidian slab leaning on a stump of crying obsidian
                int top = surface(x, z);
                if (top < -100) return;
                set(x, top + 1, z, Blocks.OBSIDIAN.defaultBlockState());
                set(x, top + 2, z, Blocks.CRYING_OBSIDIAN.defaultBlockState());
                int t = surface(x + dx, z + dz);
                if (t > -100) set(x + dx, t + 1, z + dz, Blocks.OBSIDIAN.defaultBlockState());
            }
            default -> { // a patch of old paving, half buried, with a slab or two
                for (int px = -1; px <= 1; px++)
                    for (int pz = -1; pz <= 1; pz++) {
                        if (rand(650 + i * 9 + px * 3 + pz) < 0.35) continue;
                        int t = surface(x + px, z + pz);
                        if (t < -100) continue;
                        set(x + px, t, z + pz, rand(660 + i * 9 + px * 3 + pz) < 0.5 ? ModEndStone.MOSSY_END_STONE_BRICKS.get().defaultBlockState()
                                : Blocks.END_STONE_BRICKS.defaultBlockState());
                        if (rand(670 + i * 9 + px * 3 + pz) < 0.15)
                            set(x + px, t + 1, z + pz, Blocks.END_STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
                    }
            }
        }
    }

    // ---- lived-in ground ----

    /** A free spot for something {@code half} blocks round, between {@code dMin} and {@code dMax} from the Heart, clear of {@code taken}; null if none. */
    private int[] freeSpot(List<int[]> taken, int salt, double dMin, double dMax, int half) {
        for (int t = 0; t < 12; t++) {
            double a = rand(salt + t * 3) * Math.PI * 2, d = dMin + rand(salt + t * 3 + 1) * (dMax - dMin);
            int x = (int) Math.round(Math.cos(a) * d), z = (int) Math.round(Math.sin(a) * d);
            if (free(taken, x, z, half)) return new int[] {x, z};
        }
        // None of the seeded tries was free: walk the ring from a seeded angle so a free spot, if any, is found.
        double a0 = rand(salt - 1) * Math.PI * 2;
        for (int k = 0; k < 36; k++)
            for (double d = dMin; d <= dMax + 1e-9; d += 1) {
                double a = a0 + k * Math.PI * 2 / 36;
                int x = (int) Math.round(Math.cos(a) * d), z = (int) Math.round(Math.sin(a) * d);
                if (free(taken, x, z, half)) return new int[] {x, z};
            }
        return null;
    }

    private static boolean free(List<int[]> taken, int x, int z, int half) {
        if (Math.abs(x) <= 2 + half && Math.abs(z) <= 2 + half) return false;
        for (int[] o : taken) if (Math.abs(o[0] - x) <= half + 2 && Math.abs(o[1] - z) <= half + 2) return false;
        return true;
    }

    /**
     * A small chorus crop patch the First have worked: three furrowed rows of End Stone, each set with cut chorus stubs
     * (one block, a few with a withered flower; each row keeps at least its middle one), worn ground between the rows. Dead flowers and stubs never grow, so the
     * patch stays the size it was made; the First's own crops ({@link Cairns#tend}) go on the well's plots.
     */
    private void cropPatch(int[] c) {
        boolean alongZ = rand(830) < 0.5;
        BlockState worn = ModLith.WORN_END_STONE.get().defaultBlockState(), stone = Blocks.END_STONE.defaultBlockState();
        for (int u = -2; u <= 2; u++)
            for (int v = -1; v <= 1; v++) {
                int x = c[0] + (alongZ ? v * 2 : u), z = c[1] + (alongZ ? u : v * 2);
                int fx = c[0] + (alongZ ? v * 2 + 1 : u), fz = c[1] + (alongZ ? u : v * 2 + 1);
                if (v < 1) { // the furrow beside this row
                    int ft = surface(fx, fz);
                    if (ft > -100 && level().getBlockState(at(fx, ft, fz)).is(ModGround.END_GROUND)) {
                        set(fx, ft, fz, worn);
                        clearAbove(fx, ft, fz, 2);
                    }
                }
                int top = surface(x, z);
                if (top < -100 || Math.abs(u) == 2 && rand(840 + u * 7 + v) < 0.5) continue; // the rows' ends fray
                set(x, top, z, stone);
                clearAbove(x, top, z, 3);
                double r = rand(850 + u * 11 + v * 3);
                if (r < 0.25 && u != 0) continue; // a gap where one was pulled (each row keeps its middle stub)
                set(x, top + 1, z, Blocks.CHORUS_PLANT.defaultBlockState().setValue(net.minecraft.world.level.block.PipeBlock.DOWN, true)
                        .setValue(net.minecraft.world.level.block.PipeBlock.UP, r > 0.7));
                if (r > 0.7) set(x, top + 2, z, Blocks.CHORUS_FLOWER.defaultBlockState().setValue(net.minecraft.world.level.block.ChorusFlowerBlock.AGE,
                        net.minecraft.world.level.block.ChorusFlowerBlock.DEAD_AGE));
            }
    }

    /**
     * Up to {@code firstWells.groundMarkers} small markers out between 4 and 10 blocks: a low pile (End Stone bricks under a
     * purpur slab), a bone-capped stone, and an End Rod waymark on a stub of brick wall; this sets marker {@code i} at (x, z).
     */
    private void marker(int x, int z, int i) {
        int top = surface(x, z);
        if (top < -100) return;
        clearAbove(x, top, z, 4);
        switch (i % 3) {
            case 0 -> {
                set(x, top + 1, z, Blocks.END_STONE_BRICKS.defaultBlockState());
                set(x, top + 2, z, Blocks.PURPUR_SLAB.defaultBlockState());
            }
            case 1 -> {
                set(x, top + 1, z, (rand(960 + i) < 0.5 ? Blocks.OBSIDIAN : Blocks.END_STONE).defaultBlockState());
                set(x, top + 2, z, Blocks.BONE_BLOCK.defaultBlockState());
            }
            default -> {
                set(x, top + 1, z, Blocks.END_STONE_BRICK_WALL.defaultBlockState());
                set(x, top + 2, z, Blocks.END_ROD.defaultBlockState());
            }
        }
    }

    /**
     * A worn footpath from (x0, z0) toward (tx, tz) (from the Heart: it starts at the rim): the natural ground along the
     * way trodden to Worn End Stone or set with old paving stones (End Stone bricks, a few of void slate), a step or two
     * skipped here and there, stopping a block short of what it leads to. Only open natural ground is paved, so it
     * passes round cairns, crops and the apron; it never enters the crop patch's 5x5 (its pulled-stub gaps stay bare
     * End Stone instead of turning to paving).
     */
    private void walkPath(int x0, int z0, int tx, int tz, int salt, int[] patch, PathCell cell) {
        double len = Math.hypot(tx - x0, tz - z0);
        if (len < 3) return;
        double ux = (tx - x0) / len, uz = (tz - z0) / len;
        int lx = Integer.MIN_VALUE, lz = Integer.MIN_VALUE;
        for (double d = x0 == 0 && z0 == 0 ? 3.0 : 1.2; d <= len - 1.2; d += 0.5) {
            // a gentle wobble so the path doesn't run ruler-straight
            double w = Math.sin(d * 0.9 + salt) * 0.6;
            int x = (int) Math.round(x0 + ux * d - uz * w), z = (int) Math.round(z0 + uz * d + ux * w);
            if (x == lx && z == lz || Math.abs(x) <= 2 && Math.abs(z) <= 2) continue;
            if (patch != null && Math.abs(x - patch[0]) <= 2 && Math.abs(z - patch[1]) <= 2) continue;
            lx = x;
            lz = z;
            if (rand(1000 + salt * 97 + x * 13 + z * 7) < 0.18) continue;
            cell.at(x, z, salt);
        }
    }

    /** One footpath cell: trodden End Stone or one of the old paving stones, only on open natural ground. */
    private void pave(int x, int z, int salt) {
        int top = surface(x, z);
        if (top < -100 || !level().getBlockState(at(x, top, z)).is(ModGround.END_GROUND) || !level().getBlockState(at(x, top + 1, z)).isAir()) return;
        // trodden End Stone and the old paving stones the First set in it, some of void slate
        double r = rand(1100 + salt * 89 + x * 7 + z * 13);
        set(x, top, z, r < 0.3 ? ModLith.WORN_END_STONE.get().defaultBlockState() : r < 0.6 ? Blocks.END_STONE_BRICKS.defaultBlockState()
                : r < 0.8 ? ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState() : ModGround.COBBLED_VOID_SLATE.get().defaultBlockState());
    }

    /**
     * Sculk where the First have stood: veins and a few patches round the well, never on a starter cairn (its top stays
     * free to grow) nor in the crop patch (a stub on sculk would break at its next block update).
     */
    private void sculk(List<int[]> cairns, int[] patch) {
        BlockState vein = Blocks.SCULK_VEIN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(Direction.DOWN), true);
        for (int i = 0; i < 18; i++) {
            double a = rand(700 + i) * Math.PI * 2, d = 3 + rand(710 + i) * 6;
            int x = (int) Math.round(Math.cos(a) * d), z = (int) Math.round(Math.sin(a) * d);
            if (Math.abs(x) <= 2 && Math.abs(z) <= 2) continue;
            boolean onCairn = false;
            for (int[] c : cairns) if (c[0] == x && c[1] == z) onCairn = true;
            if (onCairn || patch != null && Math.abs(x - patch[0]) <= 2 && Math.abs(z - patch[1]) <= 2) continue;
            int top = surface(x, z);
            if (top < -100 || !inClip(x, top + 1, z)) continue;
            if (rand(720 + i) < 0.3 && level().getBlockState(at(x, top, z)).is(Blocks.END_STONE)) set(x, top, z, Blocks.SCULK.defaultBlockState());
            else if (level().getBlockState(at(x, top + 1, z)).isAir()) set(x, top + 1, z, vein);
        }
    }

    /** Clears plants (and anything that isn't ground) for {@code h} blocks over relative (x, top, z). */
    private void clearAbove(int x, int top, int z, int h) {
        for (int y = top + 1; y <= top + h; y++) {
            if (!inClip(x, y, z)) continue;
            BlockState s = level().getBlockState(at(x, y, z));
            if (!s.isAir() && (s.canBeReplaced() || !s.isSolid() || s.is(Blocks.CHORUS_PLANT) || s.is(Blocks.CHORUS_FLOWER))) set(x, y, z, Blocks.AIR.defaultBlockState());
        }
    }

    /** Relative y of the ground's top block at relative (x, z) if it is in this chunk and near the well's level, else -1000. */
    int surface(int x, int z) {
        if (!inClip(x, 0, z)) return -1000;
        BlockPos p = at(x, 0, z);
        int y = level().getHeight(Heightmap.Types.OCEAN_FLOOR, p.getX(), p.getZ()) - 1 - origin.getY();
        // Stand on what is solid: skip down through chorus and plants.
        while (y > -6 && !level().getBlockState(at(x, y, z)).isSolid()) y--;
        if (Math.abs(y) > 5) return -1000;
        BlockState s = level().getBlockState(at(x, y, z));
        return s.is(ModGround.END_GROUND) || s.is(ModLith.WORN_END_STONE.get()) || s.is(Blocks.END_STONE_BRICKS) || s.is(Blocks.SCULK)
                || s.is(ModEndStone.CRACKED_END_STONE_BRICKS.get()) || s.is(ModEndStone.MOSSY_END_STONE_BRICKS.get())
                || s.is(ModGround.COBBLED_VOID_SLATE.get()) || s.is(Blocks.OBSIDIAN) ? y : -1000;
    }
}
