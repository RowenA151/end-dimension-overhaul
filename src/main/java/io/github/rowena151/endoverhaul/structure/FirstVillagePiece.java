package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModLith;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * A campsite, not a settlement: a 3×3 Void Well around its Heart in a curbed end stone brick rim with a lamp at each
 * corner, a paved court fraying out into the island, leaning obsidian stones, sculk grown where the First have stood,
 * and up to four places for the First's roles out on the cardinal sides (Rowen: "The first villages still need some
 * form of structures"): a Mender's workshop round a crying-obsidian bench, a Gatherer's house where the gathered orbs
 * glow, a Wayfinder's waystone pointing to the nearest Lattice Gate, and a bare shelter (a coral niche, a mural of the
 * First's story, or an Elder's seat). Each house takes one of three shells (a gabled hall, a lean-to, a corbelled round
 * hut) by the piece's seed, worn paths lead out to them, small camps sit on the diagonals where the ground allows, and
 * a gateway of obsidian posts stands across the way in. The houses and camps are in {@link VillagePlots}.
 * <p>
 * Every building stands on the surface (Rowen: "First structures appear to generate in the ground"): its floor is the
 * ground's own top block at the door, the sill is level with the ground outside, and a foundation fills down to the
 * island where the ground falls away. They are built of what the End gives the First (Rowen: "more end based blocks"):
 * end stone bricks, purpur taken from the cities (some of it crumbled), Worn End Stone floors, void slate footings,
 * amethyst, obsidian and crying obsidian, end rods, and the bleached coral they welcome. No wood (none grows in the
 * Wastes) and no living domain coral, which they recoil from. No beds, no farms and no doors, since the First phase.
 */
public class FirstVillagePiece extends BuildPiece {
    public static final int R = 16;
    /** How far out the role sites stand from the well, on the four cardinal sides. */
    public static final int SITE = 12;
    /** How far out the diagonal camps stand (on each axis). */
    public static final int CAMP = 9;
    /** How far out a gateway stands across a cardinal path. */
    public static final int GATE = 8;
    /** A side with no site (its ground was too uneven, or void). */
    public static final int NO_SITE = Integer.MIN_VALUE;
    public static final int SHELTER = 0, MENDER = 1, GATHERER = 2, WAYFINDER = 3;
    /** East, south, west, north: the outward direction of each site. */
    public static final int[][] OUT = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
    /** The four diagonals, for the camps. */
    public static final int[][] DIAG = {{1, 1}, {-1, 1}, {-1, -1}, {1, -1}};

    /** Each side's first air over the ground at its building's door, relative to the well's surface, or {@link #NO_SITE}. */
    private final int[] sites;
    /** The direction to the nearest Lattice Gate (a horizontal {@link Direction} 2D value), or -1 if none is near. */
    private final int gateDir;
    /** Each diagonal camp's first air over its ground, relative to the well's surface, or {@link #NO_SITE}. */
    private final int[] camps;
    /** The first air over the ground at a gateway across each cardinal path, or {@link #NO_SITE} where one can't stand. */
    private final int[] gates;
    /**
     * The yards' first air over their ground, relative to the well's surface, or {@link #NO_SITE}: slots 0 to 3 out on
     * the cardinal sides at {@link #YARD} (used where that side has no house), 4 to 7 on the diagonals at {@link #CAMP}
     * (where there is no camp). A small village fills its empty sides with gardens, stores, a shrine and a workyard.
     */
    private final int[] yards;
    /** A village saved before the yards and the halls' porch gables: its houses keep their flat fronts and it has no yards. */
    private final boolean v2;
    /** A village saved before the houses, camps and gateway: built as it was then ({@link FirstVillageLegacy}). */
    private final boolean legacy;
    /** How far out a cardinal yard stands from the well. */
    public static final int YARD = 11;

    public FirstVillagePiece(BlockPos center, long seed, int[] sites, int gateDir, int[] camps, int[] gates) {
        this(center, seed, sites, gateDir, camps, gates, new int[] {NO_SITE, NO_SITE, NO_SITE, NO_SITE, NO_SITE, NO_SITE, NO_SITE, NO_SITE});
    }

    public FirstVillagePiece(BlockPos center, long seed, int[] sites, int gateDir, int[] camps, int[] gates, int[] yards) {
        super(ModFirst.VILLAGE_PIECE.get(), center, seed,
                new BoundingBox(center.getX() - R, center.getY() - 12, center.getZ() - R, center.getX() + R, center.getY() + 14, center.getZ() + R));
        this.sites = sites;
        this.gateDir = gateDir;
        this.camps = camps;
        this.gates = gates;
        this.yards = yards;
        this.v2 = true;
        this.legacy = false;
    }

    public FirstVillagePiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModFirst.VILLAGE_PIECE.get(), tag);
        int[] s = tag.getIntArray("sites");
        this.sites = s.length == 4 ? s : none();
        this.gateDir = tag.contains("gate") ? tag.getInt("gate") : -1;
        int[] c = tag.getIntArray("camps"), g = tag.getIntArray("gates");
        this.legacy = !tag.contains("camps"); // a village from before the camps keeps its old layout
        this.camps = c.length == 4 ? c : none();
        this.gates = g.length == 4 ? g : none();
        int[] y = tag.getIntArray("yards");
        this.v2 = tag.contains("yards");
        this.yards = y.length == 8 ? y : new int[] {NO_SITE, NO_SITE, NO_SITE, NO_SITE, NO_SITE, NO_SITE, NO_SITE, NO_SITE};
    }

    private static int[] none() {
        return new int[] {NO_SITE, NO_SITE, NO_SITE, NO_SITE};
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putIntArray("sites", sites);
        tag.putInt("gate", gateDir);
        if (!legacy) {
            tag.putIntArray("camps", camps);
            tag.putIntArray("gates", gates);
            if (v2) tag.putIntArray("yards", yards);
        }
    }

    public int[] sites() {
        return sites.clone();
    }

    public int[] camps() {
        return camps.clone();
    }

    /** The yards that are built: a slot's level where its side or diagonal is otherwise empty, else {@link #NO_SITE}. */
    public int[] builtYards() {
        int[] y = {NO_SITE, NO_SITE, NO_SITE, NO_SITE, NO_SITE, NO_SITE, NO_SITE, NO_SITE};
        if (!v2 || legacy) return y;
        int way = gatewaySide();
        for (int k = 0; k < 4; k++) if (sites[k] == NO_SITE && k != way) y[k] = yards[k];
        for (int q = 0; q < 4; q++) if (camps[q] == NO_SITE) y[4 + q] = yards[4 + q];
        // One of each kind at most: the cardinal sides first, then the diagonals.
        int n = 0;
        for (int i = 0; i < 8; i++) if (y[i] != NO_SITE && ++n > VillagePlots.YARDS) y[i] = NO_SITE;
        return y;
    }

    /**
     * The role of each side: the sides that have a site, in a shuffled order, take the Wayfinder, the Mender, the
     * Gatherer and then a bare shelter, so a village with fewer sites keeps its roles first.
     */
    public int[] roles() {
        int[] order = {0, 1, 2, 3};
        for (int i = 3; i > 0; i--) {
            int j = (int) (rand(700 + i) * (i + 1));
            int t = order[i];
            order[i] = order[j];
            order[j] = t;
        }
        int[] byPriority = {WAYFINDER, MENDER, GATHERER, SHELTER}, r = {SHELTER, SHELTER, SHELTER, SHELTER};
        int next = 0;
        for (int k : order) if (sites[k] != NO_SITE) r[k] = byPriority[next++];
        return r;
    }

    /**
     * The side whose path the gateway stands across, or -1: a side with no house where a gateway can stand (the way in
     * from open ground), else the Wayfinder's side (the way on to the gates).
     */
    public int gatewaySide() {
        int[] roles = roles();
        int start = (int) (rand(1500) * 4);
        for (int i = 0; i < 4; i++) {
            int k = (start + i) % 4;
            if (sites[k] == NO_SITE && gates[k] != NO_SITE) return k;
        }
        for (int k = 0; k < 4; k++) if (sites[k] != NO_SITE && roles[k] == WAYFINDER && gates[k] != NO_SITE) return k;
        return -1;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        begin(level, box);
        if (legacy) {
            FirstVillageLegacy.build(this, level, sites, gateDir);
            return;
        }
        int[] roles = roles();
        int way = gatewaySide();
        // Paths first, so the court, houses and camps lay over their ends.
        for (int k = 0; k < 4; k++) {
            if (sites[k] != NO_SITE) path(k, 4, SITE - 3, 1500 + k * 100);
            else if (k == way) path(k, 4, GATE + 3, 1500 + k * 100);
        }
        for (int q = 0; q < 4; q++) if (camps[q] != NO_SITE) diagonalPath(q, 4, CAMP - 3);
        int[] built = builtYards();
        for (int k = 0; k < 4; k++) if (built[k] != NO_SITE) path(k, 4, YARD - 3, 1500 + k * 100);
        for (int q = 0; q < 4; q++) if (built[4 + q] != NO_SITE) diagonalPath(q, 4, CAMP - 3);
        court();
        // Standing stones, kept off the paths and camps.
        int stones = 3 + (int) (rand(1) * 2);
        double[] stoneAngles = new double[stones];
        for (int i = 0; i < stones; i++) {
            double a = (i + rand(10 + i) * 0.6) * Math.PI * 2 / stones;
            int r = 7 + (int) (rand(20 + i) * 2);
            for (int tries = 0; tries < 30 && inLane((int) Math.round(Math.cos(a) * r), (int) Math.round(Math.sin(a) * r)); tries++) a += 0.07;
            stoneAngles[i] = a;
            int sx = (int) Math.round(Math.cos(a) * r), sz = (int) Math.round(Math.sin(a) * r);
            if (!inLane(sx, sz)) stone(sx, sz, i);
        }
        // Sculk where the First have stood.
        BlockState vein = Blocks.SCULK_VEIN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(Direction.DOWN), true);
        for (int i = 0; i < 26; i++) {
            double a = rand(100 + i) * Math.PI * 2, d = 3 + rand(200 + i) * 8;
            int sx = (int) Math.round(Math.cos(a) * d), sz = (int) Math.round(Math.sin(a) * d);
            if (Math.abs(sx) <= 2 && Math.abs(sz) <= 2) continue;
            int top = surface(sx, sz);
            if (top < -100) continue;
            if (rand(300 + i) < 0.4) set(sx, top, sz, Blocks.SCULK.defaultBlockState());
            else if (level.getBlockState(at(sx, top + 1, sz)).isAir()) set(sx, top + 1, sz, vein);
        }
        // The roles' places, the camps, and the gateway.
        for (int k = 0; k < 4; k++) {
            if (sites[k] == NO_SITE) continue;
            Plot p = new Plot(OUT[k][0] * SITE, OUT[k][1] * SITE, OUT[k][0], OUT[k][1], sites[k], 2000 + k * 997);
            if (roles[k] == WAYFINDER) VillagePlots.waystone(p, gateDir, rand(1600 + k));
            else VillagePlots.house(p, roles[k], (int) (rand(1700 + k) * VillagePlots.SHELLS), rand(1800 + k), v2);
            if (k != way) pathLamp(k);
        }
        int campBase = (int) (rand(2000) * VillagePlots.CAMPS);
        for (int q = 0; q < 4; q++) {
            if (camps[q] == NO_SITE) continue;
            boolean alongX = rand(1900 + q) < 0.5;
            int fx = alongX ? DIAG[q][0] : 0, fz = alongX ? 0 : DIAG[q][1];
            Plot p = new Plot(DIAG[q][0] * CAMP, DIAG[q][1] * CAMP, fx, fz, camps[q], 3000 + q * 991);
            VillagePlots.camp(p, (campBase + q) % VillagePlots.CAMPS); // no two camps alike
        }
        // The yards on the empty sides: no two alike while there are kinds left.
        int yardBase = (int) (rand(2050) * VillagePlots.YARDS), yardNext = 0, houses = 0;
        for (int k = 0; k < 4; k++) if (sites[k] != NO_SITE && roles[k] != WAYFINDER) houses++;
        boolean hut = houses <= 1; // a village of one house or none gets a hut in its first yard
        for (int i = 0; i < 8; i++) {
            if (built[i] == NO_SITE) continue;
            Plot p;
            if (i < 4) p = new Plot(OUT[i][0] * YARD, OUT[i][1] * YARD, OUT[i][0], OUT[i][1], built[i], 5000 + i * 983);
            else {
                int q = i - 4;
                boolean alongX = rand(1950 + q) < 0.5;
                p = new Plot(DIAG[q][0] * CAMP, DIAG[q][1] * CAMP, alongX ? DIAG[q][0] : 0, alongX ? 0 : DIAG[q][1], built[i], 5000 + i * 983);
            }
            if (hut) {
                VillagePlots.yard(p, VillagePlots.HUT);
                hut = false;
            } else VillagePlots.yard(p, (yardBase + yardNext++) % VillagePlots.YARDS);
            if (i < 4) pathLamp(i);
        }
        if (way >= 0) {
            Plot g = new Plot(OUT[way][0] * GATE, OUT[way][1] * GATE, OUT[way][0], OUT[way][1], gates[way], 4000);
            VillagePlots.gateway(g, sites[way] != NO_SITE || rand(2100) < 0.5); // monoliths only on open ground, clear of a waystone
        }
        // Sometimes an End Respawn Anchor, uncharged, at the way in: between the first two stones.
        if (rand(500) < EndOverhaulConfig.anchorVillageChance()) {
            double a = (stoneAngles[0] + stoneAngles[Math.min(1, stones - 1)]) / 2;
            int ax = (int) Math.round(Math.cos(a) * 7), az = (int) Math.round(Math.sin(a) * 7);
            for (int tries = 0; tries < 30 && inLane(ax, az); tries++) {
                a += 0.07;
                ax = (int) Math.round(Math.cos(a) * 7);
                az = (int) Math.round(Math.sin(a) * 7);
            }
            int top = surface(ax, az);
            if (top > -100 && !inLane(ax, az) && level.getBlockState(at(ax, top + 1, az)).isAir())
                set(ax, top + 1, az, ModFirst.END_RESPAWN_ANCHOR.get().defaultBlockState());
        }
        // The court's Sculk Catalyst (T19): it drinks the XP the First pour into the well and spreads sculk (first/VillageSculk).
        if (inClip(CATALYST.getX(), CATALYST.getY(), CATALYST.getZ()) && rand(1400) < EndOverhaulConfig.villageCatalystChance()) {
            BlockPos cat = at(CATALYST.getX(), CATALYST.getY(), CATALYST.getZ());
            level.getChunk(cat).removeBlockEntity(cat); // a proto chunk keeps a stale block entity otherwise
            set(CATALYST.getX(), CATALYST.getY(), CATALYST.getZ(), Blocks.SCULK_CATALYST.defaultBlockState());
        }
        // Sometimes a spent Void Altar on the court, off the paths (Overcharge's point of interest). Last, so nothing
        // grows over it.
        if (inClip(ALTAR.getX(), ALTAR.getY(), ALTAR.getZ()) && rand(1300) < EndOverhaulConfig.villageOverchargeAltarChance())
            io.github.rowena151.endoverhaul.block.VoidAltarBlockEntity.placeSpent(level, at(ALTAR.getX(), ALTAR.getY(), ALTAR.getZ()), false);
    }

    /** The court's Sculk Catalyst (piece-local): set in the paving ring, across the well from the altar, off the paths. */
    public static final BlockPos CATALYST = new BlockPos(-3, 0, 2);

    /** The court's spent Void Altar (piece-local): on the paving ring, between two of the paths. */
    public static final BlockPos ALTAR = new BlockPos(3, 1, -2);

    /** The floor of site {@code k}'s building, relative to the well's surface: the ground's own top block at its door. */
    public static int floorY(int site) {
        return site - 1;
    }

    // ---- the court ----

    /**
     * The well (rim, surface, Heart, a floor under it) in a curbed rim with a lamp at each corner, a paved ring round it
     * at the well's level, and an outer apron of worn paving that follows the ground and frays out into it.
     */
    private void court() {
        BlockState bricks = Blocks.END_STONE_BRICKS.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        fill(-2, -3, -2, 2, -1, 2, Blocks.END_STONE.defaultBlockState());
        fill(-1, -1, -1, 1, -1, 1, Blocks.OBSIDIAN.defaultBlockState());
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++) {
                foundation(x, -4, z, Blocks.END_STONE.defaultBlockState(), 8);
                set(x, 0, z, Math.abs(x) == 2 || Math.abs(z) == 2 ? (Math.abs(x) == 2 && Math.abs(z) == 2
                        ? io.github.rowena151.endoverhaul.registry.ModGround.POLISHED_VOID_SLATE.get().defaultBlockState() : bricks) : ModFirst.VOID_WELL.get().defaultBlockState());
            }
        fill(-2, 1, -2, 2, 5, 2, air);
        // The curb: stairs stepping up from the court onto the rim's edges, leaving each side's middle open to the
        // well, and an end rod lamp on a wall post at each corner.
        for (int i = -1; i <= 1; i += 2)
            for (int[] e : new int[][] {{2, i}, {-2, i}, {i, 2}, {i, -2}}) {
                Direction outward = Math.abs(e[0]) == 2 ? (e[0] > 0 ? Direction.EAST : Direction.WEST) : (e[1] > 0 ? Direction.SOUTH : Direction.NORTH);
                set(e[0], 1, e[1], Blocks.END_STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, outward.getOpposite()));
            }
        for (int[] c : new int[][] {{2, 2}, {-2, 2}, {-2, -2}, {2, -2}}) {
            set(c[0], 1, c[1], Blocks.PURPUR_PILLAR.defaultBlockState());
            set(c[0], 2, c[1], Blocks.END_STONE_BRICK_WALL.defaultBlockState());
            set(c[0], 3, c[1], Blocks.END_ROD.defaultBlockState());
        }
        BlockPos heart = at(0, 0, 0);
        if (inClip(0, 0, 0)) {
            level().getChunk(heart).removeBlockEntity(heart); // a proto chunk keeps a stale block entity otherwise
            set(0, 0, 0, ModFirst.WELL_HEART.get().defaultBlockState());
        }
        // The paved ring, level with the well, then the apron that follows the ground.
        for (int x = -6; x <= 6; x++)
            for (int z = -6; z <= 6; z++) {
                if (Math.abs(x) <= 2 && Math.abs(z) <= 2) continue;
                double d = Math.sqrt(x * x + z * z), edge = 5.0 + rand(820 + x * 13 + z * 7) * 1.3;
                if (d > edge) continue;
                double pave = rand(800 + x * 17 + z);
                if (d <= 3.9) {
                    fill(x, -2, z, x, -1, z, Blocks.END_STONE.defaultBlockState());
                    foundation(x, -3, z, Blocks.END_STONE.defaultBlockState(), 6);
                    boolean ring = d > 2.9;
                    set(x, 0, z, ring ? (pave < 0.12 ? Blocks.END_STONE.defaultBlockState() : pave < 0.34 ? Blocks.PURPUR_BLOCK.defaultBlockState()
                            : pave < 0.5 ? ModLith.WORN_END_STONE.get().defaultBlockState() : bricks)
                            : (pave < 0.5 ? bricks : ModLith.WORN_END_STONE.get().defaultBlockState()));
                    fill(x, 1, z, x, 4, z, air);
                } else {
                    int top = surface(x, z);
                    if (top < -100) continue;
                    double fade = (d - 3.9) / (edge - 3.9);
                    if (rand(840 + x * 31 + z * 3) < fade * 0.7) continue; // the paving frays out
                    set(x, top, z, pave < 0.45 ? ModLith.WORN_END_STONE.get().defaultBlockState() : pave < 0.75 ? bricks
                            : pave < 0.85 ? Blocks.PURPUR_BLOCK.defaultBlockState() : Blocks.END_STONE.defaultBlockState());
                    clearAbove(x, top, z, 3);
                }
            }
        // Lamps on the court's diagonals: a purpur post, a wall, an end rod.
        for (int[] c : new int[][] {{4, 4}, {-4, 4}, {-4, -4}, {4, -4}}) {
            int top = surface(c[0], c[1]);
            if (top < -100 || rand(860 + c[0] * 3 + c[1]) < 0.25) continue;
            set(c[0], top + 1, c[1], Blocks.PURPUR_PILLAR.defaultBlockState());
            set(c[0], top + 2, c[1], Blocks.END_STONE_BRICK_WALL.defaultBlockState());
            set(c[0], top + 3, c[1], Blocks.END_ROD.defaultBlockState());
        }
    }

    /** Clears plants (and anything that isn't ground) for {@code h} blocks over relative (x, top, z). */
    private void clearAbove(int x, int top, int z, int h) {
        for (int y = top + 1; y <= top + h; y++) {
            BlockState s = level().getBlockState(at(x, y, z));
            if (!s.isAir() && (s.canBeReplaced() || !s.isSolid() || s.is(Blocks.CHORUS_PLANT) || s.is(Blocks.CHORUS_FLOWER))) set(x, y, z, Blocks.AIR.defaultBlockState());
        }
    }

    // ---- paths, stones, lamps ----

    /** Whether relative (x, z) lies on a path, a camp or the court: where nothing should stand. */
    private boolean inLane(int x, int z) {
        if (Math.abs(x) <= 4 && Math.abs(z) <= 4) return true;
        if (Math.abs(x) <= 2 || Math.abs(z) <= 2) return true;
        if (Math.abs(Math.abs(x) - Math.abs(z)) <= 1) return true; // the diagonals, out to the camps
        return false;
    }

    /** A worn path along side {@code k} from {@code from} to {@code to} out from the well: three wide with ragged edges, following the ground. */
    private void path(int k, int from, int to, int salt) {
        for (int f = from; f <= to; f++)
            for (int s = -2; s <= 2; s++) {
                double keep = Math.abs(s) == 2 ? 0.25 : Math.abs(s) == 1 ? 0.85 : 1.0;
                if (rand(salt + f * 7 + s) > keep) continue;
                pathTile(OUT[k][0] * f - OUT[k][1] * s, OUT[k][1] * f + OUT[k][0] * s, salt + f * 11 + s * 3);
            }
    }

    /** A narrower path along diagonal {@code q}. */
    private void diagonalPath(int q, int from, int to) {
        for (int t = from; t <= to; t++)
            for (int[] d : new int[][] {{0, 0}, {1, 0}, {0, 1}}) {
                if ((d[0] != 0 || d[1] != 0) && rand(2500 + q * 50 + t * 3 + d[0]) < 0.4) continue;
                pathTile(DIAG[q][0] * (t + d[0]), DIAG[q][1] * (t + d[1]), 2600 + q * 50 + t * 3 + d[0]);
            }
    }

    private void pathTile(int x, int z, int salt) {
        int top = surface(x, z);
        if (top < -100) return;
        double r = rand(salt);
        // Bricks and worn stone with purpur and void slate set among them, so the way reads against the island.
        set(x, top, z, r < 0.4 ? Blocks.END_STONE_BRICKS.defaultBlockState() : r < 0.62 ? ModLith.WORN_END_STONE.get().defaultBlockState()
                : r < 0.76 ? Blocks.PURPUR_BLOCK.defaultBlockState() : r < 0.9 ? io.github.rowena151.endoverhaul.registry.ModGround.COBBLED_VOID_SLATE.get().defaultBlockState()
                : io.github.rowena151.endoverhaul.registry.ModGround.POLISHED_VOID_SLATE.get().defaultBlockState());
        clearAbove(x, top, z, 3);
    }

    /** A low lamp beside side {@code k}'s path, half way out: a wall post with an end rod on it. */
    private void pathLamp(int k) {
        int s = rand(2200 + k) < 0.5 ? -2 : 2, f = 7;
        int x = OUT[k][0] * f - OUT[k][1] * s, z = OUT[k][1] * f + OUT[k][0] * s;
        int top = surface(x, z);
        if (top < -100) return;
        set(x, top + 1, z, Blocks.END_STONE_BRICK_WALL.defaultBlockState());
        set(x, top + 2, z, Blocks.END_ROD.defaultBlockState());
    }

    /**
     * A standing stone at relative (x, z): obsidian two to four high, its top crying obsidian or set over to one side
     * so it leans, a ring of rubble and sculk at its foot.
     */
    private void stone(int x, int z, int i) {
        int top = surface(x, z);
        if (top < -100) return;
        int h = 2 + (int) (rand(30 + i) * 3);
        BlockState obsidian = Blocks.OBSIDIAN.defaultBlockState();
        foundation(x, top, z, obsidian, 2);
        for (int y = 1; y <= h; y++) set(x, top + y, z, y == h && rand(40 + i) < 0.5 ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : obsidian);
        // A big stone has a second, shorter block beside it; a leaning one a top set over.
        int[] side = OUT[(int) (rand(45 + i) * 4)];
        if (h >= 3) {
            int top2 = surface(x + side[0], z + side[1]);
            if (top2 > -100) for (int y = 1; y <= h - 2; y++) set(x + side[0], top2 + y, z + side[1], obsidian);
        } else if (rand(46 + i) < 0.6 && inClip(x + side[0], top + h + 1, z + side[1])
                && level().getBlockState(at(x + side[0], top + h + 1, z + side[1])).isAir()) {
            set(x + side[0], top + h + 1, z + side[1], Blocks.CRYING_OBSIDIAN.defaultBlockState());
        }
        for (int[] d : OUT) {
            if (rand(50 + i * 7 + d[0] * 3 + d[1]) < 0.55) continue;
            int t = surface(x + d[0] * 2, z + d[1] * 2);
            if (t > -100) set(x + d[0] * 2, t, z + d[1] * 2, rand(60 + i * 5 + d[0] + d[1] * 2) < 0.5 ? Blocks.SCULK.defaultBlockState()
                    : io.github.rowena151.endoverhaul.registry.ModGround.COBBLED_VOID_SLATE.get().defaultBlockState());
        }
    }

    /** Relative y of the ground at relative (x, z) if it is in this chunk and near the well's level, else -1000. */
    int surface(int x, int z) {
        BlockPos p = at(x, 0, z);
        if (!inClip(x, 0, z)) return -1000;
        int y = level().getHeight(Heightmap.Types.OCEAN_FLOOR, p.getX(), p.getZ()) - 1 - origin.getY();
        if (Math.abs(y) > 5) return -1000;
        BlockState s = level().getBlockState(at(x, y, z));
        // The island's own ground, or the village's paving laid over it.
        return s.is(Blocks.END_STONE) || s.is(ModLith.WORN_END_STONE.get()) || s.is(io.github.rowena151.endoverhaul.registry.ModGround.CRUSTED_END_STONE.get())
                || s.is(Blocks.END_STONE_BRICKS) || s.is(Blocks.PURPUR_BLOCK) || s.is(io.github.rowena151.endoverhaul.registry.ModGround.COBBLED_VOID_SLATE.get())
                || s.is(io.github.rowena151.endoverhaul.registry.ModGround.POLISHED_VOID_SLATE.get()) || s.is(Blocks.SCULK) ? y : -1000;
    }

    // ---- a plot's frame ----

    /**
     * A building plot: a local frame (f outward from the well, s to the side, y relative to the well's surface) at a
     * piece-relative origin, with the first air over the ground at its door ({@code g}) and a salt for its randomness.
     */
    final class Plot {
        final int x0, z0, fx, fz, g, salt;

        Plot(int x0, int z0, int fx, int fz, int g, int salt) {
            this.x0 = x0;
            this.z0 = z0;
            this.fx = fx;
            this.fz = fz;
            this.g = g;
            this.salt = salt;
        }

        int x(int f, int s) {
            return x0 + fx * f - fz * s;
        }

        int z(int f, int s) {
            return z0 + fz * f + fx * s;
        }

        void set(int f, int y, int s, BlockState state) {
            FirstVillagePiece.this.set(x(f, s), y, z(f, s), state);
        }

        void fill(int f0, int y0, int s0, int f1, int y1, int s1, BlockState state) {
            for (int f = Math.min(f0, f1); f <= Math.max(f0, f1); f++)
                for (int s = Math.min(s0, s1); s <= Math.max(s0, s1); s++)
                    for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) set(f, y, s, state);
        }

        /** Fills the column at (f, s) downward from {@code top} through air, fluid and plants to solid ground. */
        void foundation(int f, int top, int s, BlockState state) {
            FirstVillagePiece.this.foundation(x(f, s), top, z(f, s), state, 10);
        }

        /** Whether (f, y, s) is in the chunk being built: for blocks that must not be placed blind (block entities). */
        boolean inClip(int f, int y, int s) {
            return FirstVillagePiece.this.inClip(x(f, s), y, z(f, s));
        }

        /** The ground's height at (f, s), or below -100 if unknown (another chunk) or far from the well's level. */
        int ground(int f, int s) {
            return surface(x(f, s), z(f, s));
        }

        BlockState at(int f, int y, int s) {
            return level().getBlockState(FirstVillagePiece.this.at(x(f, s), y, z(f, s)));
        }

        /** Deterministic randomness for this plot. */
        double rand(int k) {
            return FirstVillagePiece.this.rand(salt + k);
        }

        /** Deterministic randomness for a block of this plot. */
        double rand(int f, int y, int s) {
            return FirstVillagePiece.this.rand(salt + f * 73 + y * 1031 + s * 7919);
        }

        /** The world direction of a local one: +f is OUT (away from the well), -f IN, +s RIGHT, -s LEFT. */
        Direction out() {
            return Direction.fromDelta(fx, 0, fz);
        }

        Direction in() {
            return out().getOpposite();
        }

        Direction right() {
            return Direction.fromDelta(-fz, 0, fx);
        }

        Direction left() {
            return right().getOpposite();
        }

        /** The direction to the plot's centre line from side {@code s}: toward s = 0. */
        Direction towardAxis(int s) {
            return s > 0 ? left() : right();
        }
    }
}
