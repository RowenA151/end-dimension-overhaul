package io.github.rowena151.endoverhaul.structure;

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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * A campsite, not a settlement: a 3×3 Void Well around its Heart in an end stone brick rim and a paved well court,
 * three or four leaning obsidian stones, sculk grown where the First have stood, and up to four low places for the
 * First's roles out on the cardinal sides (Rowen: "The first villages still need some form of structures"): a Mender's
 * alcove with a crying-obsidian bench, a Gatherer's niche where the gathered orbs glow, a Wayfinder's marker stone
 * pointing to the nearest Lattice Gate, and a bare shelter.
 * <p>
 * Every building stands on the surface (Rowen: "First structures appear to generate in the ground"): its floor is the
 * ground's own top block at the door, the sill is level with the ground outside, and a foundation fills down to the
 * island where the ground falls away. They are built of what the End gives the First (Rowen: "more end based blocks"):
 * end stone bricks, purpur taken from the cities, Worn End Stone floors, amethyst, obsidian and crying obsidian, end
 * rods, and the bleached coral they welcome. No wood (none grows in the Wastes) and no living domain coral, which they
 * recoil from. No beds, no farms and no doors, since the First phase.
 */
public class FirstVillagePiece extends BuildPiece {
    public static final int R = 16;
    /** How far out the role sites stand from the well, on the four cardinal sides. */
    public static final int SITE = 12;
    /** A side with no site (its ground was too uneven, or void). */
    public static final int NO_SITE = Integer.MIN_VALUE;
    public static final int SHELTER = 0, MENDER = 1, GATHERER = 2, WAYFINDER = 3;
    /** East, south, west, north: the outward direction of each site. */
    private static final int[][] OUT = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};

    /** Each side's first air over the ground at its building's door, relative to the well's surface, or {@link #NO_SITE}. */
    private final int[] sites;
    /** The direction to the nearest Lattice Gate (a horizontal {@link Direction} 2D value), or -1 if none is near. */
    private final int gateDir;

    public FirstVillagePiece(BlockPos center, long seed, int[] sites, int gateDir) {
        super(ModFirst.VILLAGE_PIECE.get(), center, seed,
                new BoundingBox(center.getX() - R, center.getY() - 12, center.getZ() - R, center.getX() + R, center.getY() + 12, center.getZ() + R));
        this.sites = sites;
        this.gateDir = gateDir;
    }

    public FirstVillagePiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModFirst.VILLAGE_PIECE.get(), tag);
        int[] s = tag.getIntArray("sites");
        this.sites = s.length == 4 ? s : new int[] {NO_SITE, NO_SITE, NO_SITE, NO_SITE};
        this.gateDir = tag.contains("gate") ? tag.getInt("gate") : -1;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putIntArray("sites", sites);
        tag.putInt("gate", gateDir);
    }

    public int[] sites() {
        return sites.clone();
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

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        begin(level, box);
        // The well: rim, surface, heart, and a floor under it.
        fill(-2, -2, -2, 2, -1, 2, Blocks.END_STONE.defaultBlockState());
        fill(-1, -1, -1, 1, -1, 1, Blocks.OBSIDIAN.defaultBlockState());
        fill(-2, 0, -2, 2, 0, 2, Blocks.END_STONE_BRICKS.defaultBlockState());
        fill(-1, 0, -1, 1, 0, 1, ModFirst.VOID_WELL.get().defaultBlockState());
        fill(-2, 1, -2, 2, 4, 2, Blocks.AIR.defaultBlockState());
        // The Wellkeeper's court: a ring of paving round the rim.
        for (int x = -4; x <= 4; x++)
            for (int z = -4; z <= 4; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= 2.9 || d > 3.9 || Math.abs(x) <= 2 && Math.abs(z) <= 2) continue;
                fill(x, -2, z, x, -1, z, Blocks.END_STONE.defaultBlockState());
                double pave = rand(800 + x * 17 + z);
                set(x, 0, z, pave < 0.12 ? Blocks.END_STONE.defaultBlockState() : pave < 0.34 ? Blocks.PURPUR_BLOCK.defaultBlockState()
                        : pave < 0.5 ? ModLith.WORN_END_STONE.get().defaultBlockState() : Blocks.END_STONE_BRICKS.defaultBlockState());
                fill(x, 1, z, x, 3, z, Blocks.AIR.defaultBlockState());
            }
        BlockPos heart = at(0, 0, 0);
        if (inClip(0, 0, 0)) {
            level.getChunk(heart).removeBlockEntity(heart); // a proto chunk keeps a stale block entity otherwise
            set(0, 0, 0, ModFirst.WELL_HEART.get().defaultBlockState());
        }
        // Standing stones.
        int stones = 3 + (int) (rand(1) * 2);
        for (int i = 0; i < stones; i++) {
            double a = (i + rand(10 + i) * 0.6) * Math.PI * 2 / stones;
            int r = 6 + (int) (rand(20 + i) * 2);
            int sx = (int) Math.round(Math.cos(a) * r), sz = (int) Math.round(Math.sin(a) * r);
            int top = surface(sx, sz);
            if (top < -100) continue;
            int h = 2 + (int) (rand(30 + i) * 2);
            for (int y = 0; y < h; y++) set(sx, top + 1 + y, sz, (y == h - 1 && rand(40 + i) < 0.5 ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN).defaultBlockState());
        }
        // Sculk where the First have stood.
        for (int i = 0; i < 18; i++) {
            double a = rand(100 + i) * Math.PI * 2, d = 3 + rand(200 + i) * 5;
            int sx = (int) Math.round(Math.cos(a) * d), sz = (int) Math.round(Math.sin(a) * d);
            int top = surface(sx, sz);
            if (top < -100) continue;
            if (rand(300 + i) < 0.4) set(sx, top, sz, Blocks.SCULK.defaultBlockState());
            else set(sx, top + 1, sz, Blocks.SCULK_VEIN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(Direction.DOWN), true));
        }
        // The roles' places, and the paths the First walk out to them.
        int[] roles = roles();
        for (int k = 0; k < 4; k++) {
            if (sites[k] == NO_SITE) continue;
            for (int f = 4; f <= SITE - 3; f++) {
                if (rand(900 + k * 31 + f) < 0.35) continue;
                int sx = OUT[k][0] * f, sz = OUT[k][1] * f;
                int top = surface(sx, sz);
                if (top > -100) set(sx, top + 1, sz, Blocks.SCULK_VEIN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(Direction.DOWN), true));
            }
            if (roles[k] == WAYFINDER) wayfinder(k, sites[k]);
            else shelter(k, sites[k], roles[k]);
        }
        // Sometimes an End Respawn Anchor, uncharged, at the way in: between the first two stones.
        if (rand(500) < io.github.rowena151.endoverhaul.config.EndOverhaulConfig.anchorVillageChance()) {
            double a = (rand(10) * 0.6 + 1 + rand(11) * 0.6) / 2 * Math.PI * 2 / stones;
            int ax = (int) Math.round(Math.cos(a) * 6), az = (int) Math.round(Math.sin(a) * 6);
            int top = surface(ax, az);
            if (top > -100) set(ax, top + 1, az, ModFirst.END_RESPAWN_ANCHOR.get().defaultBlockState());
        }
        // The court's Sculk Catalyst (T19): it drinks the XP the First pour into the well and spreads sculk (first/VillageSculk).
        if (inClip(CATALYST.getX(), CATALYST.getY(), CATALYST.getZ())
                && rand(1400) < io.github.rowena151.endoverhaul.config.EndOverhaulConfig.villageCatalystChance()) {
            BlockPos cat = at(CATALYST.getX(), CATALYST.getY(), CATALYST.getZ());
            level.getChunk(cat).removeBlockEntity(cat); // a proto chunk keeps a stale block entity otherwise
            set(CATALYST.getX(), CATALYST.getY(), CATALYST.getZ(), Blocks.SCULK_CATALYST.defaultBlockState());
        }
        // Sometimes a spent Void Altar on the court, off the paths (Overcharge's point of interest). Last, so nothing
        // grows over it.
        if (inClip(ALTAR.getX(), ALTAR.getY(), ALTAR.getZ())
                && rand(1300) < io.github.rowena151.endoverhaul.config.EndOverhaulConfig.villageOverchargeAltarChance())
            io.github.rowena151.endoverhaul.block.VoidAltarBlockEntity.placeSpent(level, at(ALTAR.getX(), ALTAR.getY(), ALTAR.getZ()), false);
    }

    /** The court's Sculk Catalyst (piece-local): set in the paving ring, across the well from the altar, off the paths. */
    public static final BlockPos CATALYST = new BlockPos(-3, 0, 2);

    /** The court's spent Void Altar (piece-local): on the paving ring, between two of the paths. */
    public static final BlockPos ALTAR = new BlockPos(3, 1, -2);

    /** Piece-relative (x, z) of site {@code k}'s local (f outward, s sideways). */
    private int[] local(int k, int f, int s) {
        int ox = OUT[k][0], oz = OUT[k][1];
        return new int[] {ox * (SITE + f) - oz * s, oz * (SITE + f) + ox * s};
    }

    private void lset(int k, int f, int y, int s, BlockState state) {
        int[] p = local(k, f, s);
        set(p[0], y, p[1], state);
    }

    /** The floor of site {@code k}'s building, relative to the well's surface: the ground's own top block at its door. */
    public static int floorY(int site) {
        return site - 1;
    }

    /**
     * A low shelter, 5×5, standing on the surface: {@code g} is the first air over the ground at its door, so the floor
     * is the ground's top block (g - 1), the sill is level with the ground outside, and a foundation fills down under
     * it. Obsidian-footed purpur pillars at the corners, walls of end stone bricks patched with purpur and Worn End
     * Stone, a Worn End Stone floor round an amethyst block, an open doorway facing the well under a purpur lintel, a
     * slab roof open to the sky at its middle, and an End Rod on each corner beside the door.
     */
    private void shelter(int k, int g, int role) {
        BlockState bricks = Blocks.END_STONE_BRICKS.defaultBlockState(), stone = Blocks.END_STONE.defaultBlockState(),
                obsidian = Blocks.OBSIDIAN.defaultBlockState(), air = Blocks.AIR.defaultBlockState(),
                slab = Blocks.END_STONE_BRICK_SLAB.defaultBlockState(), purpur = Blocks.PURPUR_BLOCK.defaultBlockState(),
                pillar = Blocks.PURPUR_PILLAR.defaultBlockState(), purpurSlab = Blocks.PURPUR_SLAB.defaultBlockState(),
                worn = ModLith.WORN_END_STONE.get().defaultBlockState();
        for (int f = -2; f <= 2; f++)
            for (int s = -2; s <= 2; s++) {
                boolean corner = Math.abs(f) == 2 && Math.abs(s) == 2, wall = Math.abs(f) == 2 || Math.abs(s) == 2;
                int[] p = local(k, f, s);
                foundation(p[0], g - 2, p[1], wall ? bricks : stone, 8);
                lset(k, f, g - 1, s, corner ? obsidian : wall ? bricks : f == 0 && s == 0 ? Blocks.AMETHYST_BLOCK.defaultBlockState()
                        : rand(1200 + k * 97 + f * 13 + s * 7) < 0.3 ? purpur : worn);
                for (int y = g; y <= g + 3; y++) {
                    BlockState st = air;
                    if (corner) st = y == g ? obsidian : pillar;
                    else if (wall) {
                        double roll = rand(1000 + k * 97 + f * 13 + s * 7 + y);
                        st = roll < 0.1 ? air : roll < 0.3 ? purpur : roll < 0.4 ? worn : bricks;
                    }
                    lset(k, f, y, s, st);
                }
                lset(k, f, g + 4, s, corner ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : f == 0 && s == 0 ? air : wall ? slab : purpurSlab);
                for (int y = g + 5; y <= g + 6; y++) lset(k, f, y, s, air);
            }
        // The way in, facing the well: no door, the sill level with the ground outside, a purpur lintel over it.
        for (int y = g; y <= g + 2; y++) lset(k, -2, y, 0, air);
        lset(k, -2, g + 3, 0, pillar.setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, OUT[k][0] != 0 ? Direction.Axis.Z : Direction.Axis.X));
        int[] step = local(k, -3, 0);
        foundation(step[0], g - 1, step[1], bricks, 6); // where the ground outside falls away
        for (int y = g; y <= g + 2; y++) lset(k, -3, y, 0, air);
        for (int s = -2; s <= 2; s += 4) lset(k, -2, g + 5, s, Blocks.END_ROD.defaultBlockState());
        switch (role) {
            case MENDER -> {
                // The Mender's bench along the back wall, a crystal growing on it.
                for (int s = -1; s <= 1; s++) lset(k, 1, g, s, Blocks.CRYING_OBSIDIAN.defaultBlockState());
                lset(k, 1, g + 1, 0, Blocks.AMETHYST_CLUSTER.defaultBlockState());
            }
            case GATHERER -> {
                // Gathered orbs glow in the back wall; the floor is grown over where they are tended.
                for (int s = -1; s <= 1; s++) lset(k, 2, g + 1, s, Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState());
                for (int f = -1; f <= 1; f++)
                    for (int s = -1; s <= 1; s++) if (rand(1100 + f * 5 + s) < 0.6) lset(k, f, g - 1, s, Blocks.SCULK.defaultBlockState());
            }
            default -> {
                // A bare shelter keeps what the First welcome: bleached coral, set in end stone at the back.
                for (int s = -1; s <= 1; s += 2) {
                    lset(k, 1, g - 1, s, stone);
                    lset(k, 1, g, s, io.github.rowena151.endoverhaul.registry.ModCoral.BLEACHED_DOMAIN_CORAL.get().defaultBlockState());
                }
            }
        }
    }

    /**
     * The Wayfinder's marker, on the surface: a footing of bricks and purpur in the ground's top layer, then an obsidian
     * stone, a purpur pillar, crying obsidian and an End Rod pointing to the nearest Lattice Gate (up, if none is near).
     */
    private void wayfinder(int k, int g) {
        for (int f = -1; f <= 1; f++)
            for (int s = -1; s <= 1; s++) {
                int[] p = local(k, f, s);
                foundation(p[0], g - 2, p[1], Blocks.END_STONE.defaultBlockState(), 8);
                lset(k, f, g - 1, s, (f == 0 || s == 0 ? Blocks.END_STONE_BRICKS : Blocks.PURPUR_BLOCK).defaultBlockState());
                for (int y = g; y <= g + 4; y++) lset(k, f, y, s, Blocks.AIR.defaultBlockState());
            }
        lset(k, 0, g, 0, Blocks.OBSIDIAN.defaultBlockState());
        lset(k, 0, g + 1, 0, Blocks.PURPUR_PILLAR.defaultBlockState());
        lset(k, 0, g + 2, 0, Blocks.CRYING_OBSIDIAN.defaultBlockState());
        Direction to = gateDir < 0 ? Direction.UP : Direction.from2DDataValue(gateDir);
        lset(k, 0, g + 3, 0, Blocks.END_ROD.defaultBlockState().setValue(net.minecraft.world.level.block.EndRodBlock.FACING, to));
    }

    /** Relative y of the ground at relative (x, z) if it is in this chunk and near the well's level, else -1 sentinel (negative). */
    private int surface(int x, int z) {
        BlockPos p = at(x, 0, z);
        if (!inClip(x, 0, z)) return -1000;
        int y = level().getHeight(Heightmap.Types.OCEAN_FLOOR, p.getX(), p.getZ()) - 1 - origin.getY();
        return Math.abs(y) <= 4 && level().getBlockState(at(x, y, z)).is(Blocks.END_STONE) ? y : -1000;
    }
}
