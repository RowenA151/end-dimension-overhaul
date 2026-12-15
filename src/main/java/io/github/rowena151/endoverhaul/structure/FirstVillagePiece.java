package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.registry.ModFirst;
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
 * pointing to the nearest Lattice Gate, and a bare shelter. Low carved end stone and obsidian, half sunk into the
 * island; no beds, no farms and no doors, since the First phase.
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

    /** Each side's ground at its site, relative to the well's surface, or {@link #NO_SITE}. */
    private final int[] sites;
    /** The direction to the nearest Lattice Gate (a horizontal {@link Direction} 2D value), or -1 if none is near. */
    private final int gateDir;

    public FirstVillagePiece(BlockPos center, long seed, int[] sites, int gateDir) {
        super(ModFirst.VILLAGE_PIECE.get(), center, seed,
                new BoundingBox(center.getX() - R, center.getY() - 8, center.getZ() - R, center.getX() + R, center.getY() + 8, center.getZ() + R));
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
                set(x, 0, z, (rand(800 + x * 17 + z) < 0.15 ? Blocks.END_STONE : Blocks.END_STONE_BRICKS).defaultBlockState());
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
    }

    /** Piece-relative (x, z) of site {@code k}'s local (f outward, s sideways). */
    private int[] local(int k, int f, int s) {
        int ox = OUT[k][0], oz = OUT[k][1];
        return new int[] {ox * (SITE + f) - oz * s, oz * (SITE + f) + ox * s};
    }

    private void lset(int k, int f, int y, int s, BlockState state) {
        int[] p = local(k, f, s);
        set(p[0], y, p[1], state);
    }

    /**
     * A low shelter, 5×5, its floor sunk a block below the ground ({@code g} is the ground's first air, so the floor
     * is at g - 2 and the doorway steps down one block), walls of end
     * stone bricks with obsidian corners, an open doorway facing the well and a slab roof open to the sky at its middle.
     */
    private void shelter(int k, int g, int role) {
        BlockState bricks = Blocks.END_STONE_BRICKS.defaultBlockState(), stone = Blocks.END_STONE.defaultBlockState(),
                obsidian = Blocks.OBSIDIAN.defaultBlockState(), air = Blocks.AIR.defaultBlockState(),
                slab = Blocks.END_STONE_BRICK_SLAB.defaultBlockState();
        for (int f = -2; f <= 2; f++)
            for (int s = -2; s <= 2; s++) {
                for (int y = g - 5; y <= g - 3; y++) lset(k, f, y, s, stone);
                lset(k, f, g - 2, s, bricks);
                boolean corner = Math.abs(f) == 2 && Math.abs(s) == 2, wall = Math.abs(f) == 2 || Math.abs(s) == 2;
                for (int y = g - 1; y <= g + 1; y++) lset(k, f, y, s, corner ? obsidian : wall ? (rand(1000 + k * 97 + f * 13 + s * 7 + y) < 0.12 ? air : bricks) : air);
                lset(k, f, g + 2, s, corner ? obsidian : f == 0 && s == 0 ? air : slab);
                for (int y = g + 3; y <= g + 4; y++) lset(k, f, y, s, air);
            }
        for (int y = g - 1; y <= g + 1; y++) lset(k, -2, y, 0, air); // the way in, facing the well: no door
        // A step up to it where the ground outside falls away.
        for (int y = g - 3; y <= g - 1; y++) lset(k, -3, y, 0, y == g - 1 ? bricks : stone);
        for (int y = g; y <= g + 1; y++) lset(k, -3, y, 0, air);
        switch (role) {
            case MENDER -> {
                // The Mender's bench along the back wall.
                for (int s = -1; s <= 1; s++) lset(k, 1, g - 1, s, Blocks.CRYING_OBSIDIAN.defaultBlockState());
            }
            case GATHERER -> {
                // Gathered orbs glow in the back wall; the floor is grown over where they are tended.
                for (int s = -1; s <= 1; s++) lset(k, 2, g, s, Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState());
                for (int f = -1; f <= 1; f++)
                    for (int s = -1; s <= 1; s++) if (rand(1100 + f * 5 + s) < 0.6) lset(k, f, g - 2, s, Blocks.SCULK.defaultBlockState());
            }
            default -> {
            }
        }
    }

    /** The Wayfinder's marker: an obsidian stone on a brick footing, an End Rod on top pointing to the nearest Lattice Gate (up, if none is near). */
    private void wayfinder(int k, int g) {
        for (int f = -1; f <= 1; f++)
            for (int s = -1; s <= 1; s++) {
                for (int y = g - 4; y <= g - 2; y++) lset(k, f, y, s, Blocks.END_STONE.defaultBlockState());
                lset(k, f, g - 1, s, Blocks.END_STONE_BRICKS.defaultBlockState());
                for (int y = g; y <= g + 4; y++) lset(k, f, y, s, Blocks.AIR.defaultBlockState());
            }
        for (int y = g; y <= g + 1; y++) lset(k, 0, y, 0, Blocks.OBSIDIAN.defaultBlockState());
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
