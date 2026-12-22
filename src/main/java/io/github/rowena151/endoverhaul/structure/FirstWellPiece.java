package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.MarginConfig;
import io.github.rowena151.endoverhaul.config.VillageConfig;
import io.github.rowena151.endoverhaul.config.WellAgeConfig;
import io.github.rowena151.endoverhaul.first.Cairns;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModLith;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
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
 * a small ragged islet of End Stone is raised for it.
 * <p>
 * Round the court stand the shells of a few houses (2026-12-22, {@link FirstHouse}): doorways toward the well, a worn
 * street out to each, a lamp still burning here and there. Where the land falls short of them it is raised to carry them.
 * <p>
 * Its age (w5 ticket C, {@link FirstWellSites.Age}) changes the court, never the basin: a BORDER well near a domain has
 * half its rim gone, thin paving and sculk, Dimensional Tears standing near and Fragment Rubble in the broken rim; an
 * OLD well deep in the Wastes sits in a stepped plinth with a ring of standing First columns and a reliquary niche
 * holding one Cracked Vault. Every age keeps the full 3x3 basin and Heart, so every well can be entered.
 */
public class FirstWellPiece extends BuildPiece {
    public static final int R = 14;
    /** The most a village with houses reaches from its Heart, and how far below the well's level land counts as falling short. */
    public static final int VILLAGE_R = 27, RAISE_UNDER = 3;
    /** The court's own share of a village's ground, from the Heart. */
    private static final double COURT_GROUND = 14;
    /** Starter cairns stand between these distances from the Heart. */
    public static final int STARTER_MIN = 5, STARTER_MAX = 9;
    /** The islet's radius and its deepest hang. */
    private static final int ISLET_R = 12, ISLET_DEPTH = 10;
    private final boolean islet;
    private final FirstWellSites.Age age;
    /**
     * The axes (bit k: {@code +x, +z, -x, -z}) an old well's reliquary niche may stand on: where world gen found ground
     * out there (off an islet), so the niche never hangs over an edge. All four on an islet (the piece raises its own).
     */
    private final int vaultSides;
    public static final int ALL_SIDES = 0b1111;
    private final List<FirstHouse> houses;

    public FirstWellPiece(BlockPos centre, long seed, boolean islet) {
        this(centre, seed, islet, FirstWellSites.Age.COMMON);
    }

    public FirstWellPiece(BlockPos centre, long seed, boolean islet, FirstWellSites.Age age) {
        this(centre, seed, islet, age, ALL_SIDES);
    }

    public FirstWellPiece(BlockPos centre, long seed, boolean islet, FirstWellSites.Age age, int vaultSides) {
        this(centre, seed, islet, age, vaultSides, List.of());
    }

    public FirstWellPiece(BlockPos centre, long seed, boolean islet, FirstWellSites.Age age, int vaultSides, List<FirstHouse> houses) {
        super(ModFirst.VILLAGE_PIECE.get(), centre, seed, box(centre, houses.isEmpty() ? R : VILLAGE_R, houses.isEmpty() ? 14 : 24));
        this.islet = islet;
        this.age = age;
        this.vaultSides = vaultSides;
        this.houses = List.copyOf(houses);
    }

    private static BoundingBox box(BlockPos c, int r, int down) {
        return new BoundingBox(c.getX() - r, c.getY() - down, c.getZ() - r, c.getX() + r, c.getY() + 20, c.getZ() + r);
    }

    /**
     * The houses a well with these terms gets: off the court's own things, on ground that holds them ({@code ground}:
     * its height relative to the Heart at an offset). Pure but for {@code ground}.
     */
    public static List<FirstHouse> planHouses(BlockPos centre, long seed, boolean islet, FirstWellSites.Age age, int vaultSides, java.util.function.IntBinaryOperator ground) {
        int want = age == FirstWellSites.Age.BORDER ? VillageConfig.housesBorder() : VillageConfig.houses();
        if (want <= 0) return List.of();
        FirstWellPiece court = new FirstWellPiece(centre, seed, islet, age, vaultSides);
        Layout plan = court.layout();
        List<int[]> taken = new ArrayList<>(plan.columns());
        taken.addAll(plan.tears());
        for (int[] m : new int[][] {plan.mast(), plan.vault()})
            if (m != null) for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) taken.add(new int[] {m[0] + dx, m[1] + dz});
        return FirstHouse.plan(want, court::rand, taken, VillageConfig.radius(), ground);
    }

    /** The village's houses (none round a lone well). */
    public List<FirstHouse> houses() {
        return houses;
    }

    public FirstWellPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModFirst.VILLAGE_PIECE.get(), tag);
        this.islet = tag.getBoolean("islet");
        FirstWellSites.Age a = FirstWellSites.Age.COMMON; // a well saved before the ages is common
        for (FirstWellSites.Age v : FirstWellSites.Age.values()) if (v.name().equals(tag.getString("age"))) a = v;
        this.age = a;
        this.vaultSides = tag.contains("vault_sides") ? tag.getInt("vault_sides") : ALL_SIDES;
        int[] h = tag.getIntArray("houses");
        List<FirstHouse> list = new ArrayList<>();
        for (int i = 0; i + 6 <= h.length; i += 6) list.add(FirstHouse.decode(h, i));
        this.houses = List.copyOf(list);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putBoolean("islet", islet);
        tag.putString("age", age.name());
        tag.putInt("vault_sides", vaultSides);
        tag.putIntArray("houses", houses.stream().flatMapToInt(h -> java.util.Arrays.stream(h.encode())).toArray());
    }

    public FirstWellSites.Age age() {
        return age;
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
        // The Waymast (Dec 21) next: the court's landmark, on the side of the longest causeway; the rest gives way to it.
        int[] mast = MarginConfig.waymast() ? mastSpot(taken) : null;
        // An old well's reliquary niche and columns are planned first after the starters: the rest gives way to them.
        int[] vault = age == FirstWellSites.Age.OLD ? vaultSpot(taken) : null;
        List<int[]> columns = age == FirstWellSites.Age.OLD ? columnSpots(taken, vault) : List.of();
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
        List<int[]> tears = age == FirstWellSites.Age.BORDER ? tearSpots(taken, built(cairns, patch, fragments, mast)) : List.of();
        return new Layout(cairns, patch, fragments, markers, columns, vault, tears, mast);
    }

    /**
     * See {@link #layout()}. An old well's {@code columns} ({x, z}) and {@code vault} ({x, z, dx, dz}: the vault's
     * column and the way it faces, toward the Heart; null with none), a border well's {@code tears} ({x, z, alongX 0/1}),
     * and the Waymast's middle {@code mast} ({x, z}; null with none).
     */
    public record Layout(List<int[]> cairns, int[] patch, List<int[]> fragments, List<int[]> markers, List<int[]> columns, int[] vault, List<int[]> tears, int[] mast) {}

    /** The world position of an old well's Cracked Vault, or null (not old, no loot table, or no room for the niche). */
    public BlockPos vaultPos() {
        int[] v = layout().vault();
        return v == null ? null : at(v[0], 1, v[1]);
    }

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
        if (!houses.isEmpty()) raiseVillage();
        else if (islet) raiseIslet();
        well();
        if (age == FirstWellSites.Age.OLD && WellAgeConfig.oldPlinth()) plinth();
        apron();
        for (FirstWellSites.Starter s : starters()) cairn(s);
        Layout plan = layout();
        // Lived-in ground (2026-12-18): a lone well read as a ruin with a few stones; a worked crop patch, small
        // markers and worn footpaths out to everything make it a place the First come back to.
        for (int[] f : plan.fragments()) fragment(f[2], f[0], f[1], f[3] == 1, f[4], plan.cairns());
        if (plan.patch() != null) cropPatch(plan.patch()); // after the fragments: a fallen pillar never lies over a stub
        for (int[] m : plan.markers()) marker(m[0], m[1], m[2]);
        for (int[] c : plan.columns()) column(c[0], c[1]);
        if (plan.vault() != null) niche(plan.vault());
        if (EndOverhaulConfig.wellPaths()) walkPaths(plan, this::pave);
        sculk(plan.cairns(), plan.patch());
        for (int[] t : plan.tears()) tear(t[0], t[1], t[2] == 1);
        if (age == FirstWellSites.Age.BORDER) rubble();
        if (plan.mast() != null) mast(plan.mast()[0], plan.mast()[1]);
        if (!houses.isEmpty()) new FirstHouseBuilder(this).build(plan);
    }

    // ---- the Waymast (Dec 21) ----

    /** The Waymast's height (plinth to cap): a broken stump at a border well, the full mast at an old one; never over 16. */
    public int mastHeight() {
        return switch (age) {
            case BORDER -> MarginConfig.waymastHeightBorder();
            case OLD -> MarginConfig.waymastHeightOld();
            default -> MarginConfig.waymastHeight();
        };
    }

    /** Where the Waymast's lamp hangs (world position), or null: no mast, or a border well's stump that carries none. */
    public BlockPos lampPos() {
        int[] m = layout().mast();
        if (m == null || age == FirstWellSites.Age.BORDER) return null;
        return at(m[0], mastHeight() - 1, m[1]);
    }

    /**
     * The Waymast's middle: {@code margin.waymastOffset} from the Heart toward the far end of the well's longest
     * causeway (a seeded way with none), turned round the court until its 3x3 plinth is clear of the starters and on
     * the islet. Its footprint goes into {@code taken}. Pure: the seed, the Heart and the causeways (seed maths).
     */
    private int[] mastSpot(List<int[]> taken) {
        double ang = rand(1700) * Math.PI * 2, best = -1;
        var l = io.github.rowena151.endoverhaul.lattice.EndLattice.forSeed(seed);
        var cw = io.github.rowena151.endoverhaul.worldgen.CausewayStones.of(l);
        if (cw != null) {
            int region = io.github.rowena151.endoverhaul.worldgen.FirstSites.wells(l).region();
            int ox = origin.getX(), oz = origin.getZ();
            for (var k : cw.links(Math.floorDiv(ox, region), Math.floorDiv(oz, region))) {
                boolean atA = Math.abs(k.ax() - ox) <= 1 && Math.abs(k.az() - oz) <= 1;
                int fx = atA ? k.bx() : k.ax(), fz = atA ? k.bz() : k.az();
                double d = Math.hypot(fx - ox, fz - oz);
                if (d > best) {
                    best = d;
                    ang = Math.atan2(fz - oz, fx - ox);
                }
            }
        }
        int off = MarginConfig.waymastOffset();
        for (int k = 0; k < 18; k++) {
            double a = ang + (k + 1) / 2 * (k % 2 == 0 ? 1 : -1) * Math.toRadians(20);
            int cx = (int) Math.round(Math.cos(a) * off), cz = (int) Math.round(Math.sin(a) * off);
            boolean ok = true;
            for (int dx = -1; dx <= 1 && ok; dx++)
                for (int dz = -1; dz <= 1 && ok; dz++) ok = clearOf(taken, cx + dx, cz + dz) && onIslet(cx + dx, cz + dz);
            if (!ok) continue;
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) taken.add(new int[] {cx + dx, cz + dz});
            return new int[] {cx, cz};
        }
        return null;
    }

    /**
     * The Waymast at (x, z), built at the well's level (not the column's ground) so its blocks agree across chunks: a
     * 3x3 Void Slate plinth, a purpur shaft banded with Void Slate every 5, and a crown of four End Rod-capped posts
     * round a Pale Froglight lamp under a slate cap. A border well's is a broken stump with no crown, its fallen top
     * lying beside it. The lamp's colour for each player is drawn by the client ({@code first.WaymastLamps}).
     */
    private void mast(int x, int z) {
        BlockState slate = ModGround.VOID_SLATE.get().defaultBlockState(), polished = ModGround.POLISHED_VOID_SLATE.get().defaultBlockState(),
                bricks = ModGround.VOID_SLATE_BRICKS.get().defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        int h = mastHeight();
        boolean border = age == FirstWellSites.Age.BORDER;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                foundation(x + dx, -1, z + dz, Blocks.END_STONE.defaultBlockState(), 8);
                set(x + dx, 0, z + dz, slate);
                set(x + dx, 1, z + dz, dx == 0 && dz == 0 ? polished : slate);
                for (int y = 2; y <= h + 1; y++) if (dx != 0 || dz != 0) set(x + dx, y, z + dz, air);
            }
        int shaftTop = border ? h : h - 2;
        for (int y = 2; y <= shaftTop; y++) set(x, y, z, y % 5 == 0 ? bricks : Blocks.PURPUR_PILLAR.defaultBlockState());
        if (border) {
            // the fallen top: a few pillar blocks lying on the ground beside the stump
            int fx = mastFallX(), len = mastFallLength();
            for (int i = 0; i < len; i++)
                set(x + fx + (fx > 0 ? i : -i), 1, z, Blocks.PURPUR_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
            return;
        }
        set(x, h - 1, z, ModTearPond.PALE_FROGLIGHT.get().defaultBlockState());
        set(x, h, z, polished);
        for (int dx = -1; dx <= 1; dx += 2)
            for (int dz = -1; dz <= 1; dz += 2) {
                set(x + dx, h - 2, z + dz, Blocks.END_STONE_BRICK_WALL.defaultBlockState());
                set(x + dx, h - 1, z + dz, Blocks.END_STONE_BRICK_WALL.defaultBlockState());
                set(x + dx, h, z + dz, Blocks.END_ROD.defaultBlockState());
            }
    }

    /** Every footpath of the site, cell by cell: rim to each cairn, fragment, the patch and each marker, then a trail round between near neighbours. */
    private void walkPaths(Layout plan, PathCell cell) {
        List<int[]> ends = new ArrayList<>(plan.cairns());
        for (int[] f : plan.fragments()) ends.add(new int[] {f[0], f[1]});
        if (plan.patch() != null) ends.add(plan.patch());
        for (int[] m : plan.markers()) ends.add(new int[] {m[0], m[1]});
        if (plan.vault() != null) ends.add(new int[] {plan.vault()[0] + plan.vault()[2] * 2, plan.vault()[1] + plan.vault()[3] * 2}); // up to the niche's mouth
        for (int i = 0; i < ends.size(); i++) walkPath(0, 0, ends.get(i)[0], ends.get(i)[1], i, plan, cell);
        // and a trail round from each thing to its neighbour, where they are near enough to walk between
        ends.sort(java.util.Comparator.comparingDouble(e -> Math.atan2(e[1], e[0])));
        for (int i = 0; i < ends.size() && ends.size() > 2; i++) {
            int[] a = ends.get(i), b = ends.get((i + 1) % ends.size());
            if (Math.hypot(a[0] - b[0], a[1] - b[1]) <= 9) walkPath(a[0], a[1], b[0], b[1], 40 + i, plan, cell);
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
        int reach = Math.min(R, isletRadius() + 1);
        for (int x = -reach; x <= reach; x++)
            for (int z = -reach; z <= reach; z++) {
                double r = Math.hypot(x, z), rim = isletRim(x, z);
                if (r > rim) continue;
                double t = 1 - r / (rim + 0.5);
                int depth = 1 + (int) Math.round((ISLET_DEPTH - 1) * Math.pow(t, 1.3) + rand(4100 + x * 31 + z) * 1.5);
                for (int y = -depth; y <= 0; y++) set(x, y, z, stone);
                for (int y = 1; y <= 4; y++) set(x, y, z, Blocks.AIR.defaultBlockState());
            }
    }

    /**
     * The village's ground: wherever the land within its ragged edge falls {@link #RAISE_UNDER} or more below the well,
     * End Stone is raised to the well's level, thin at the edge and hanging deepest under the middle, resting on whatever
     * is under it. On an islet the court itself is levelled first, as {@link #raiseIslet} does. Each column is decided
     * from itself alone, so chunks agree.
     */
    private void raiseVillage() {
        BlockState stone = Blocks.END_STONE.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        double keel = VillageConfig.keel();
        for (int x = -VILLAGE_R; x <= VILLAGE_R; x++)
            for (int z = -VILLAGE_R; z <= VILLAGE_R; z++) {
                if (!inClip(x, 0, z)) continue;
                double in = villageGround(x, z);
                if (in <= 0) continue;
                boolean court = islet && Math.hypot(x, z) <= isletRim(x, z);
                if (!court && landTop(x, z) >= -RAISE_UNDER) continue;
                // thin at the edge, deep under the middle, with slow swells and a few longer teeth: no turned bowl
                int depth = 1 + (int) Math.round(keel * (1 - Math.exp(-in / 7.5)) * (0.65 + 0.7 * wave(x, z, 4.0, 4300)) + rand(4100 + x * 57 + z) * 1.8);
                int top = !court && in < 1.1 && rand(4200 + x * 57 + z) < 0.5 ? -1 : 0;
                for (int y = top; y >= -depth; y--) {
                    BlockState there = inClip(x, y, z) ? level().getBlockState(at(x, y, z)) : stone;
                    if (y < 0 && there.isSolid()) break; // it rests on what is here
                    set(x, y, z, stone);
                }
                if (court) for (int y = 1; y <= 4; y++) set(x, y, z, air);
            }
    }

    /**
     * How far inside the village's ground (x, z) lies, blocks (0 or less: outside). The ground follows what stands on it:
     * the court, and a few blocks round each house, run together with a slow ragged edge, so no bare ring is left over.
     */
    private double villageGround(int x, int z) {
        double yard = VillageConfig.yard(), in = COURT_GROUND - Math.hypot(x, z);
        for (FirstHouse h : houses) {
            // off the house's own square, measured from its middle
            int mid = (h.kind().depth - 1) / 2;
            double du = Math.max(0, Math.abs((x - h.x()) * -h.dz() + (z - h.z()) * h.dx()) - h.kind().half);
            double dv = Math.max(0, Math.abs((x - h.x()) * -h.dx() + (z - h.z()) * -h.dz() - mid) - mid - 0.5);
            double off = yard - Math.hypot(du, dv);
            // joined smoothly: two yards that meet make one bay of ground, not a notch
            double k = 4, m = Math.max(k - Math.abs(in - off), 0) / k;
            in = Math.max(in, off) + m * m * k / 4;
        }
        return in + (wave(x, z, 3.1, 4400) - 0.5) * 3.2 + (rand(4500 + x * 57 + z) - 0.5) * 0.7;
    }

    /** Relative y of the top solid block at (x, z), wherever it is (at the world's floor over the void). */
    private int landTop(int x, int z) {
        BlockPos p = at(x, 0, z);
        int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level(), Heightmap.Types.OCEAN_FLOOR, p.getX(), p.getZ()) - 1;
        while (y > level().getMinBuildHeight() && (!level().getBlockState(new BlockPos(p.getX(), y, p.getZ())).isSolid() || skin(x, y - origin.getY(), z))) y--;
        return y - origin.getY();
    }

    /** Smooth seeded waves over the ground, 0..1. */
    private double wave(int x, int z, double size, int salt) {
        double p = rand(salt) * 6.28, q = rand(salt + 1) * 6.28;
        return 0.5 + 0.25 * (Math.sin(x / size + p) + Math.sin(z / size * 1.13 + q + x / size * 0.6));
    }

    /** The islet's radius: an old well's is wider, to carry its ring of columns. */
    private int isletRadius() {
        return age == FirstWellSites.Age.OLD ? ISLET_R + 1 : ISLET_R;
    }

    /** The islet's ragged edge in the direction of (x, z): its radius less a seeded bite (one of 18 around). */
    private double isletRim(double x, double z) {
        int bucket = Math.floorMod((int) Math.floor(Math.atan2(z, x) / (2 * Math.PI) * 18), 18);
        return isletRadius() - rand(4000 + bucket) * 2.2;
    }

    /** Whether column (x, z) stands on ground the piece can rely on: anywhere off an islet, within its edge on one. */
    private boolean onIslet(int x, int z) {
        return !islet || Math.hypot(x, z) <= isletRim(x, z) - 0.8;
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
                if (age == FirstWellSites.Age.BORDER && brokenRim(x, z)) {
                    set(x, 0, z, Blocks.AIR.defaultBlockState()); // a stone gone: a gap down to the bed it lay on
                    continue;
                }
                if (age == FirstWellSites.Age.OLD) { // a whole rim: dressed bricks, void slate at the corners
                    set(x, 0, z, Math.abs(x) == 2 && Math.abs(z) == 2 ? ModGround.POLISHED_VOID_SLATE.get().defaultBlockState()
                            : r < 0.25 ? ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState() : bricks);
                    continue;
                }
                set(x, 0, z, r < 0.18 ? Blocks.END_STONE.defaultBlockState() : r < 0.45 ? ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState()
                        : r < 0.6 ? ModEndStone.MOSSY_END_STONE_BRICKS.get().defaultBlockState() : bricks);
            }
        // A few stubs of the old curb still stand on the rim's corners.
        for (int[] c : new int[][] {{2, 2}, {-2, 2}, {-2, -2}, {2, -2}}) {
            double r = rand(200 + c[0] * 3 + c[1]);
            if (age != FirstWellSites.Age.COMMON) continue; // an old well's corners carry its plinth; a border well's have fallen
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
                if (age == FirstWellSites.Age.BORDER && rand(310 + x * 11 + z * 5) >= WellAgeConfig.borderPavingShare()) continue;
                if (age == FirstWellSites.Age.OLD && WellAgeConfig.oldPlinth() && Math.abs(x) <= 3 && Math.abs(z) <= 3) continue; // the plinth's own ring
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

    static boolean cairnAt(List<int[]> cairns, int x, int z) {
        for (int[] c : cairns) if (c[0] == x && c[1] == z) return true;
        return false;
    }

    /** How far fragment {@code i}'s fallen pillar lies from its base: seeded, but stopping short of any starter cairn. */
    private int pillarLength(int i, int x, int z, int dx, int dz, List<int[]> cairns) {
        int len = 2 + (int) (rand(640 + i) * 2);
        for (int k = 1; k <= len; k++) if (cairnAt(cairns, x + dx * k, z + dz * k)) return k - 1;
        return len;
    }

    /**
     * Every column {x, z} (offsets from the Heart) the site may build into or pave besides its starter cairns, from
     * {@link #layout()} alone: the fragments' footprints, the crop patch's 5x5, the markers, an old well's columns and
     * niche, a border well's tears and the footpaths. None of them is ever a starter cairn's column.
     */
    public List<int[]> footprint() {
        Layout plan = layout();
        List<int[]> out = new ArrayList<>(pathCells());
        for (int[] f : plan.fragments()) out.addAll(fragmentCells(f, plan.cairns()));
        if (plan.patch() != null)
            for (int px = -2; px <= 2; px++) for (int pz = -2; pz <= 2; pz++) out.add(new int[] {plan.patch()[0] + px, plan.patch()[1] + pz});
        for (int[] m : plan.markers()) out.add(new int[] {m[0], m[1]});
        for (int[] c : plan.columns()) out.add(new int[] {c[0], c[1]});
        for (int[] t : plan.tears()) out.add(new int[] {t[0], t[1]});
        if (plan.vault() != null)
            for (int px = -1; px <= 1; px++) for (int pz = -1; pz <= 1; pz++) out.add(new int[] {plan.vault()[0] + px, plan.vault()[1] + pz});
        return out;
    }

    /** A fragment of kind 0 (a broken wall), 1 (a fallen pillar), 2 (a leaning obsidian slab) or 3 (old paving) at (x, z). */
    private void fragment(int kind, int x, int z, boolean alongZ, int i, List<int[]> cairns) {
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
                int len = pillarLength(i, x, z, dx, dz, cairns);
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

    // ---- ages (w5 ticket C) ----

    /**
     * Whether a border well's rim stone at (x, z) is gone ({@code wellAges.borderRimLoss} of them). With any loss at
     * all, at least one is: if no stone's roll falls under the share, the lowest roll's stone goes (2026-12-21: sixteen
     * independent rolls left one border well in 65536 whole; the game test's 64 seeds met one in CI, seed 31).
     */
    private boolean brokenRim(int x, int z) {
        double loss = WellAgeConfig.borderRimLoss(), r = rand(150 + x * 7 + z);
        if (r < loss) return true;
        if (loss <= 0) return false;
        for (int i = -2; i <= 2; i++)
            for (int k = -2; k <= 2; k++) {
                if (Math.max(Math.abs(i), Math.abs(k)) != 2) continue;
                double o = rand(150 + i * 7 + k);
                if (o < loss || o < r) return false;
            }
        return true;
    }

    /** Whether nothing in {@code taken} stands within a block of (x, z) and it lies inside the court. */
    private static boolean clearOf(List<int[]> taken, int x, int z) {
        if (Math.abs(x) > R - 1 || Math.abs(z) > R - 1 || Math.abs(x) <= 3 && Math.abs(z) <= 3) return false;
        for (int[] t : taken) if (Math.abs(t[0] - x) <= 1 && Math.abs(t[1] - z) <= 1) return false;
        return true;
    }

    /**
     * An old well's reliquary niche: {x, z, fx, fz}, the vault's column {@code wellAges.oldVaultRadius} out on one of the
     * four axes that have ground ({@code vaultSides}; a seeded one first, then the others, shifted aside if a starter cairn is in the way) and the way it
     * faces (to the Heart). Its 3x3 footprint and mouth go into {@code taken}. Null with no loot table or no room.
     */
    private int[] vaultSpot(List<int[]> taken) {
        if (WellAgeConfig.oldVaultLoot() == null) return null;
        int r = WellAgeConfig.oldVaultRadius(), k0 = (int) (rand(1500) * 4);
        int[][] axes = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
        for (int k = 0; k < 4; k++) {
            if ((vaultSides & 1 << (k0 + k) % 4) == 0) continue; // no ground out there: the niche would hang over the edge
            int ux = axes[(k0 + k) % 4][0], uz = axes[(k0 + k) % 4][1], px = -uz, pz = ux;
            for (int in = 0; in <= 2; in++)
            for (int shift : new int[] {0, 1, -1, 2, -2}) {
                int cx = ux * (r - in) + px * shift, cz = uz * (r - in) + pz * shift;
                boolean ok = true;
                for (int l = -1; l <= 1 && ok; l++)
                    for (int d = -1; d <= 1 && ok; d++)
                        ok = clearOf(taken, cx + px * l + ux * d, cz + pz * l + uz * d) && onIslet(cx + px * l + ux * d, cz + pz * l + uz * d);
                if (!ok) continue;
                for (int l = -1; l <= 1; l++)
                    for (int d = -1; d <= 1; d++) taken.add(new int[] {cx + px * l + ux * d, cz + pz * l + uz * d});
                return new int[] {cx, cz, -ux, -uz};
            }
        }
        return null;
    }

    /** An old well's standing columns: {@code oldColumns} spread round the court, {@code oldColumnRadius} out, clear of everything planned. */
    private List<int[]> columnSpots(List<int[]> taken, int[] vault) {
        List<int[]> out = new ArrayList<>();
        int lo = WellAgeConfig.oldColumnsMin(), hi = WellAgeConfig.oldColumnsMax();
        int n = lo + (int) (rand(1600) * (hi - lo + 1));
        if (n <= 0) return out;
        double a0 = rand(1601) * Math.PI * 2;
        int rMin = WellAgeConfig.oldColumnRadiusMin(), rMax = WellAgeConfig.oldColumnRadiusMax();
        for (int i = 0; i < n; i++)
            for (int t = 0; t < 5; t++) {
                double a = a0 + i * Math.PI * 2 / n + (t == 0 ? (rand(1610 + i) - 0.5) * 0.3 : (t % 2 == 1 ? 1 : -1) * ((t + 1) / 2) * 0.12);
                double r = rMin + rand(1620 + i * 7 + t) * (rMax - rMin);
                if (islet) r = Math.min(r, isletRim(Math.cos(a), Math.sin(a)) - 1.2); // on an islet, inside its edge
                int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
                if (!clearOf(taken, x, z) || !onIslet(x, z)) continue;
                // A column keeps its distance from the niche, so the vault's face stays open to the court.
                if (vault != null && Math.abs(x - vault[0]) <= 3 && Math.abs(z - vault[1]) <= 3) continue;
                taken.add(new int[] {x, z});
                out.add(new int[] {x, z});
                break;
            }
        // Too few found room by their own angles: sweep the ring for spots left, so an old well always stands its least.
        for (int s = 0; s < 48 && out.size() < lo; s++) {
            double a = a0 + s * Math.PI * 2 / 48 + Math.PI / n;
            for (int r = rMin; r <= rMax && out.size() < lo; r++) {
                double rr = islet ? Math.min(r, isletRim(Math.cos(a), Math.sin(a)) - 1.2) : r;
                int x = (int) Math.round(Math.cos(a) * rr), z = (int) Math.round(Math.sin(a) * rr);
                if (!clearOf(taken, x, z) || !onIslet(x, z)) continue;
                if (vault != null && Math.abs(x - vault[0]) <= 3 && Math.abs(z - vault[1]) <= 3) continue;
                taken.add(new int[] {x, z});
                out.add(new int[] {x, z});
                break;
            }
        }
        return out;
    }

    /**
     * The columns the planned things build on beyond their one spot in {@code taken}: the fragments' whole footprints
     * (a fallen pillar lies up to three blocks out), the crop patch's 5x5 and a border Waymast's fallen top. A tear on one
     * of them found no ground or was built over (2026-12-21: about one border well in twenty stood a tear short).
     */
    private List<int[]> built(List<int[]> cairns, int[] patch, List<int[]> fragments, int[] mast) {
        List<int[]> out = new ArrayList<>();
        for (int[] f : fragments) out.addAll(fragmentCells(f, cairns));
        if (patch != null)
            for (int px = -2; px <= 2; px++) for (int pz = -2; pz <= 2; pz++) out.add(new int[] {patch[0] + px, patch[1] + pz});
        if (mast != null && age == FirstWellSites.Age.BORDER) {
            int fx = mastFallX(), len = mastFallLength();
            for (int i = 0; i < len; i++) out.add(new int[] {mast[0] + fx + (fx > 0 ? i : -i), mast[1]});
        }
        return out;
    }

    /** Which way a border Waymast's top fell along x (2 or -2: where its first block lies) and how many blocks it lies. */
    private int mastFallX() {
        return rand(1710) < 0.5 ? 2 : -2;
    }

    private int mastFallLength() {
        return 2 + (int) (rand(1711) * 2);
    }

    /** The columns fragment {@code f} ({x, z, kind, alongZ, index}) builds on. */
    private List<int[]> fragmentCells(int[] f, List<int[]> cairns) {
        List<int[]> out = new ArrayList<>();
        int x = f[0], z = f[1], dx = f[3] == 1 ? 0 : 1, dz = f[3] == 1 ? 1 : 0;
        switch (f[2]) {
            case 0 -> { for (int k = -1; k <= 1; k++) out.add(new int[] {x + dx * k, z + dz * k}); }
            case 1 -> { for (int k = 0; k <= pillarLength(f[4], x, z, dx, dz, cairns); k++) out.add(new int[] {x + dx * k, z + dz * k}); }
            case 2 -> { out.add(new int[] {x, z}); out.add(new int[] {x + dx, z + dz}); }
            default -> { for (int px = -1; px <= 1; px++) for (int pz = -1; pz <= 1; pz++) out.add(new int[] {x + px, z + pz}); }
        }
        return out;
    }

    /**
     * A border well's Dimensional Tears: {@code borderTears} spots {@code borderTearRadius} out, clear of everything
     * planned ({@code taken}) and of the columns it builds on ({@code built}): {x, z, alongX}.
     */
    private List<int[]> tearSpots(List<int[]> taken, List<int[]> built) {
        List<int[]> out = new ArrayList<>();
        int lo = WellAgeConfig.borderTearsMin(), hi = WellAgeConfig.borderTearsMax();
        int n = lo + (int) (rand(1700) * (hi - lo + 1));
        double a0 = rand(1701) * Math.PI * 2;
        int rMin = WellAgeConfig.borderTearMinRadius(), rMax = WellAgeConfig.borderTearMaxRadius();
        for (int i = 0; i < n; i++)
            for (int t = 0; t < 8; t++) {
                double a = a0 + i * Math.PI * 2 / Math.max(1, n) + t * 0.45 + (rand(1710 + i) - 0.5) * 0.6;
                double r = rMin + rand(1720 + i * 7 + t) * (rMax - rMin);
                int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
                if (!clearOf(taken, x, z) || !clearOf(built, x, z) || !onIslet(x, z)) continue;
                taken.add(new int[] {x, z});
                // Across the line to the Heart, so the tear's face turns toward the well.
                out.add(new int[] {x, z, Math.abs(x) < Math.abs(z) ? 1 : 0});
                break;
            }
        // Too crowded for the seeded tries (2026-12-21: about one border well in 3000 planned none): walk the ring from
        // the seeded angle so the well keeps at least borderTearsMin tears where there is any room.
        walk:
        while (out.size() < lo) {
            for (int k = 0; k < 36; k++)
                for (int r = rMin; r <= rMax; r++) {
                    double a = a0 + k * Math.PI * 2 / 36;
                    int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
                    if (!clearOf(taken, x, z) || !clearOf(built, x, z) || !onIslet(x, z)) continue;
                    taken.add(new int[] {x, z});
                    out.add(new int[] {x, z, Math.abs(x) < Math.abs(z) ? 1 : 0});
                    continue walk;
                }
            break;
        }
        return out;
    }

    /**
     * An old well's plinth, its two courses stepping up to the basin: a ring of polished void slate paving round the
     * rim, set in the ground, and on the rim a curb of brick slabs with void slate blocks at its corners.
     */
    private void plinth() {
        BlockState slate = ModGround.POLISHED_VOID_SLATE.get().defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        for (int x = -3; x <= 3; x++)
            for (int z = -3; z <= 3; z++) {
                int ring = Math.max(Math.abs(x), Math.abs(z));
                if (ring == 3) {
                    foundation(x, -1, z, Blocks.END_STONE.defaultBlockState(), 6);
                    set(x, 0, z, (x + z & 1) == 0 ? slate : ModGround.VOID_SLATE_BRICKS.get().defaultBlockState());
                    for (int y = 1; y <= 3; y++) set(x, y, z, air);
                } else if (ring == 2) {
                    boolean corner = Math.abs(x) == 2 && Math.abs(z) == 2;
                    set(x, 1, z, corner ? slate : Blocks.END_STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
                }
            }
    }

    /** A standing First column on the ground at (x, z): a polished void slate base, two purpur pillars and an End Rod cap. */
    private void column(int x, int z) {
        int top = surface(x, z);
        if (top < -100) return;
        clearAbove(x, top, z, 5);
        set(x, top + 1, z, ModGround.POLISHED_VOID_SLATE.get().defaultBlockState());
        set(x, top + 2, z, Blocks.PURPUR_PILLAR.defaultBlockState());
        set(x, top + 3, z, Blocks.PURPUR_PILLAR.defaultBlockState());
        set(x, top + 4, z, Blocks.END_ROD.defaultBlockState());
    }

    /**
     * An old well's reliquary niche at {x, z, fx, fz}: a void slate alcove (back wall, cheeks, a lintel and a slab roof
     * with an End Rod on it) on a slate floor at the well's level, its Cracked Vault facing the Heart. Built at the
     * well's level, not the column's ground, so its blocks agree across chunks.
     */
    private void niche(int[] v) {
        var loot = WellAgeConfig.oldVaultLoot();
        if (loot == null) return;
        int cx = v[0], cz = v[1], fx = v[2], fz = v[3], ux = -fx, uz = -fz, px = -uz, pz = ux;
        BlockState bricks = ModGround.VOID_SLATE_BRICKS.get().defaultBlockState(), slate = ModGround.POLISHED_VOID_SLATE.get().defaultBlockState();
        BlockState slab = ModGround.VOID_SLATE_BRICK_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        for (int l = -1; l <= 1; l++)
            for (int d = -1; d <= 1; d++) {
                int x = cx + px * l + ux * d, z = cz + pz * l + uz * d;
                foundation(x, -1, z, Blocks.END_STONE.defaultBlockState(), 8);
                set(x, 0, z, d == -1 ? (l == 0 ? slate : ModLith.WORN_END_STONE.get().defaultBlockState()) : slate);
                for (int y = 1; y <= 5; y++) set(x, y, z, Blocks.AIR.defaultBlockState());
                if (d == -1) continue; // the mouth stays open
                boolean back = d == 1, cheek = l != 0;
                if (back || cheek) {
                    set(x, 1, z, bricks);
                    set(x, 2, z, bricks);
                }
                set(x, 3, z, l == 0 && d == 0 ? slate : slab);
            }
        set(cx, 2, cz, slate); // the lintel over the vault
        set(cx, 4, cz, Blocks.END_ROD.defaultBlockState());
        if (inClip(cx, 1, cz)) {
            BlockPos p = at(cx, 1, cz);
            level().getChunk(p).removeBlockEntity(p); // a proto chunk keeps a stale block entity otherwise
            Direction facing = Direction.fromDelta(fx, 0, fz);
            set(cx, 1, cz, io.github.rowena151.endoverhaul.registry.ModEnchanting.CRACKED_VAULT.get().defaultBlockState()
                    .setValue(io.github.rowena151.endoverhaul.block.CrackedVaultBlock.FACING, facing == null ? Direction.NORTH : facing));
            if (level().getBlockEntity(p) instanceof io.github.rowena151.endoverhaul.block.CrackedVaultBlockEntity c) c.setLoot(loot);
        }
    }

    /** A Dimensional Tear standing a block over the ground at (x, z), three high, as the Wastes' own stand. */
    private void tear(int x, int z, boolean alongX) {
        int top = surface(x, z);
        if (top < -100) return;
        clearAbove(x, top, z, 4);
        if (!level().getBlockState(at(x, top + 1, z)).isAir()) return;
        BlockState t = io.github.rowena151.endoverhaul.registry.ModTear.DIMENSIONAL_TEAR.get().defaultBlockState()
                .setValue(io.github.rowena151.endoverhaul.tear.DimensionalTearBlock.AXIS, alongX ? Direction.Axis.X : Direction.Axis.Z);
        for (int y = 2; y <= 4; y++) set(x, top + y, z, t);
    }

    /**
     * A border well's salvage: {@code borderRubble} heaps of Fragment Rubble in the gaps of its broken rim (or on a
     * standing rim stone where there are too few gaps), in a seeded order round the rim.
     */
    private void rubble() {
        int lo = WellAgeConfig.borderRubbleMin(), hi = WellAgeConfig.borderRubbleMax();
        int n = lo + (int) (rand(1800) * (hi - lo + 1));
        List<int[]> gaps = new ArrayList<>(), stones = new ArrayList<>();
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++) {
                if (Math.abs(x) <= 1 && Math.abs(z) <= 1) continue;
                (brokenRim(x, z) ? gaps : stones).add(new int[] {x, z});
            }
        java.util.Comparator<int[]> seeded = java.util.Comparator.comparingDouble(c -> rand(1810 + c[0] * 7 + c[1]));
        gaps.sort(seeded);
        stones.sort(seeded);
        BlockState heap = io.github.rowena151.endoverhaul.registry.ModCities.FRAGMENT_RUBBLE.get().defaultBlockState();
        for (int i = 0; i < n; i++) {
            if (i < gaps.size()) set(gaps.get(i)[0], 0, gaps.get(i)[1], heap);
            else if (i - gaps.size() < stones.size()) set(stones.get(i - gaps.size())[0], 1, stones.get(i - gaps.size())[1], heap);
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
    private void walkPath(int x0, int z0, int tx, int tz, int salt, Layout plan, PathCell cell) {
        int[] patch = plan.patch();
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
            // never over a starter cairn: its top (End Stone, often) would read as open ground and be paved over
            if (cairnAt(plan.cairns(), x, z)) continue;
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
        int count = age == FirstWellSites.Age.BORDER ? (int) Math.round(18 * WellAgeConfig.borderSculkShare()) : 18;
        for (int i = 0; i < count; i++) {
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
    void clearAbove(int x, int top, int z, int h) {
        for (int y = top + 1; y <= top + h; y++) {
            if (!inClip(x, y, z)) continue;
            BlockState s = level().getBlockState(at(x, y, z));
            if (!s.isAir() && (s.canBeReplaced() || !s.isSolid() || skin(x, y, z) || s.is(Blocks.CHORUS_PLANT) || s.is(Blocks.CHORUS_FLOWER)))
                set(x, y, z, Blocks.AIR.defaultBlockState());
        }
    }

    /**
     * Whether the block at relative (x, y, z) is a skin on the ground with nothing to stand on: a sculk vein is solid to
     * the heightmaps but has no collision, so a builder clears it and stands on the ground under it (2026-12-21: a vein
     * on a border well's tear spot cost it the tear).
     */
    private boolean skin(int x, int y, int z) {
        BlockPos p = at(x, y, z);
        BlockState s = level().getBlockState(p);
        return !s.isAir() && s.getCollisionShape(level(), p).isEmpty();
    }

    /** Relative y of the ground's top block at relative (x, z) if it is in this chunk and near the well's level, else -1000. */
    int surface(int x, int z) {
        if (!inClip(x, 0, z)) return -1000;
        BlockPos p = at(x, 0, z);
        int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level(), Heightmap.Types.OCEAN_FLOOR, p.getX(), p.getZ()) - 1 - origin.getY();
        // Stand on what is solid: skip down through chorus and plants, and through sculk veins and the like (solid to the
        // heightmap, but only a skin on the ground).
        while (y > -6 && (!level().getBlockState(at(x, y, z)).isSolid() || skin(x, y, z))) y--;
        if (Math.abs(y) > 5) return -1000;
        BlockState s = level().getBlockState(at(x, y, z));
        return s.is(ModGround.END_GROUND) || s.is(ModLith.WORN_END_STONE.get()) || s.is(Blocks.END_STONE_BRICKS) || s.is(Blocks.SCULK)
                || s.is(ModEndStone.CRACKED_END_STONE_BRICKS.get()) || s.is(ModEndStone.MOSSY_END_STONE_BRICKS.get())
                || s.is(ModGround.COBBLED_VOID_SLATE.get()) || s.is(Blocks.OBSIDIAN) ? y : -1000;
    }
}
