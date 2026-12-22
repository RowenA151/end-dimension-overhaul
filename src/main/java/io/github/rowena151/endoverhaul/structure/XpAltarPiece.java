package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModRift;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * A ruined XP Altar site, one of three seeded layouts turned to one of four facings: a sunken ring of broken
 * pillars, a roofless chapel, or a henge of leaning stones. Each has a deepslate floor at the median ground height
 * (footings on the low side, a retaining wall where it cuts into a slope), a stepped dais with the altar, and a sculk
 * bloom on the floor that always holds at least three repairs' worth of fuel within the altar's reach.
 * <p>
 * Every column reads only the ground of its own chunk (see {@link #ground}), so the build is the same whichever
 * chunk is generated first. Coordinates in the layout methods are local: {@link #put} turns them by {@link #rot}.
 */
public class XpAltarPiece extends BuildPiece {
    public static final int VARIANTS = 3;
    static final int RING = 0, CHAPEL = 1, HENGE = 2;
    /** Half-width of the site: the henge's fallen stones reach this far. */
    private static final int R = 11;

    private final int variant, rot;
    /** A piece saved before the ruined sites: its stored box and origin fit only the old 9×9 platform, so it keeps that. */
    private final boolean legacy;

    public XpAltarPiece(BlockPos center, long seed, int variant, int rot) {
        super(ModRift.XP_ALTAR_PIECE.get(), center, seed,
                new BoundingBox(center.getX() - R, center.getY() - 1, center.getZ() - R, center.getX() + R, center.getY() + 8, center.getZ() + R));
        this.variant = Math.floorMod(variant, VARIANTS);
        this.rot = Math.floorMod(rot, 4);
        this.legacy = false;
    }

    public XpAltarPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModRift.XP_ALTAR_PIECE.get(), tag);
        this.variant = Math.floorMod(tag.getInt("variant"), VARIANTS);
        this.rot = Math.floorMod(tag.getInt("rot"), 4);
        this.legacy = !tag.contains("variant");
    }

    /** The site's centre: the floor's standing level over the altar's column. */
    public BlockPos center() {
        return origin;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        if (legacy) return;
        tag.putInt("variant", variant);
        tag.putInt("rot", rot);
    }

    @Override
    protected void build(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        if (legacy) {
            platform();
            return;
        }
        int[] a = altarSpot();
        terrain();
        switch (variant) {
            case CHAPEL -> chapel();
            case HENGE -> henge();
            default -> ring();
        }
        dais(a[0], a[1]);
        sculk(a[0], a[1]);
    }

    /** The old 9×9 platform, for pieces saved before this layout; the origin is its floor's surface block. */
    private void platform() {
        int r = 4;
        fill(-r, -3, -r, r, -2, r, Blocks.COBBLED_DEEPSLATE.defaultBlockState());
        fill(-r, -1, -r, r, -1, r, Blocks.DEEPSLATE_TILES.defaultBlockState());
        fill(-r, 0, -r, r, 3, r, Blocks.AIR.defaultBlockState());
        int want = Math.max(3 * EndOverhaulConfig.altarSculkCost(), 12), placed = 0;
        for (int i = 0; i < 200 && placed < want; i++) {
            int x = (int) (rand(i * 2) * (2 * r + 1)) - r, z = (int) (rand(i * 2 + 1) * (2 * r + 1)) - r;
            if (Math.abs(x) <= 1 && Math.abs(z) <= 1) continue;
            set(x, -1, z, Blocks.SCULK.defaultBlockState());
            placed++;
        }
        set(0, -1, 0, Blocks.REINFORCED_DEEPSLATE.defaultBlockState());
        set(0, 0, 0, ModRift.XP_ALTAR.get().defaultBlockState());
        BlockState candle = Blocks.CYAN_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true);
        for (int[] c : new int[][] {{-r, -r}, {-r, r}, {r, -r}, {r, r}}) {
            set(c[0], 0, c[1], Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
            set(c[0], 1, c[1], candle);
        }
    }

    // ---- layout ----

    /** The altar's local column. */
    private int[] altarSpot() {
        return new int[] {0, -shift()};
    }

    /** Whether local (x, z) is paved floor. */
    private boolean plaza(int x, int z) {
        return switch (variant) {
            case CHAPEL -> Math.abs(x) <= 5 && Math.abs(z) <= 6 || Math.abs(x) <= 1 && z == 7;
            case HENGE -> Math.sqrt(x * x + z * z) <= 5.3 + 1.3 * noise(x, z, 4, 11);
            default -> x * x + z * z <= 6.6 * 6.6;
        };
    }

    /** Columns a wall, pillar or stone stands on, kept free of fuel so the bloom stays where it can be seen. */
    private boolean occupied(int x, int z) {
        if (variant == CHAPEL) return Math.abs(x) == 5 || Math.abs(z) == 6;
        if (variant == RING) for (int[] p : ringPillars()) if (p[0] == x && p[1] == z) return true;
        return false;
    }

    private boolean nearPlaza(int x, int z) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) if (plaza(x + dx, z + dz)) return true;
        return false;
    }

    // ---- ground, floor and apron ----

    private void terrain() {
        for (int x = -R; x <= R; x++)
            for (int z = -R - shift(); z <= R - shift(); z++) {
                if (!in(x, z)) continue;
                int g = ground(x, z);
                clearTrees(x, z, g);
                if (plaza(x, z)) {
                    Direction out = rimOut(x, z);
                    // On the low side the floor's rim is a moulded lip over a recessed footing, between piers.
                    if (out != null && g <= -4 && pierGap(x, z) >= 0.8) lip(x, z, g, out);
                    else if (out == null && g <= -DEEP) undercroft(x, z);
                    else footing(x, -2, z);
                    put(x, -1, z, floor(x, z));
                    int top = Math.min(Math.max(g + 1, 5), 13);
                    for (int y = 0; y <= top; y++) put(x, y, z, Blocks.AIR.defaultBlockState());
                } else if (nearPlaza(x, z) && g >= 0) {
                    // The site cuts into the slope here: face the cut with a dry-laid retaining wall.
                    int h = Math.min(g, 5);
                    for (int y = 0; y <= h; y++) put(x, y, z, y == h && g <= 5 ? capstone(x, y, z) : rubbleWall(x, y, z));
                } else {
                    apron(x, z, g);
                }
            }
        // Piers where the rim stands high over falling ground, each braced by a stepped buttress.
        for (int x = -R; x <= R; x++)
            for (int z = -R - shift(); z <= R - shift(); z++) {
                if (!in(x, z) || !plaza(x, z)) continue;
                Direction out = rimOut(x, z);
                if (out == null || pierGap(x, z) >= 0.8) continue;
                int g = ground(x, z);
                if (g > -4) continue;
                pier(x, z, g, out);
            }
    }

    /**
     * Trees over the site: a shrine kept clear, so logs and leaves standing in, under or hanging over the floor and
     * its near ground are cut away (those already grown here from a neighbouring chunk; new trees are kept off by
     * {@link #clearing}).
     */
    private void clearTrees(int x, int z, int g) {
        double d = Math.sqrt(x * x + (z + shift()) * (z + shift()));
        if (!plaza(x, z) && !nearPlaza(x, z) && d > R - 1) return;
        for (int y = g + 1; y <= 30; y++) {
            BlockState s = get(x, y, z);
            if (s == null) return;
            if (s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES) || s.is(Blocks.VINE) || s.is(Blocks.BEE_NEST))
                put(x, y, z, Blocks.AIR.defaultBlockState());
        }
    }

    /** Trees are kept this far (blocks) from an altar's centre: a clearing round the shrine, canopies and all. */
    public static final int CLEARING = R + 4;

    /** The outward side of a floor column on the plaza's rim, or null inside the floor. */
    private Direction rimOut(int x, int z) {
        for (Direction d : Direction.Plane.HORIZONTAL) if (!plaza(x + d.getStepX(), z + d.getStepZ())) return d;
        return null;
    }

    /**
     * How far (blocks along the rim) a rim column is from the nearest pier: piers stand at even steps round the floor,
     * on a round site under the ring's pillars, on the chapel at its corners and between.
     */
    private double pierGap(int x, int z) {
        if (variant == CHAPEL) {
            if (z == 7) return 0; // the porch step is all pier
            int cx = Math.max(-5, Math.min(5, x)), cz = Math.max(-6, Math.min(6, z));
            double t = perimeter(cx, cz);
            double k = Math.round(t / 5.5) * 5.5;
            return Math.abs(t - k);
        }
        double r = Math.max(1, Math.sqrt(x * x + z * z)), a = Math.atan2(z, x), step = Math.PI / 4;
        double off = a - Math.PI / 8;
        double k = Math.round(off / step) * step;
        return Math.abs(off - k) * r;
    }

    /**
     * A recessed stretch of the rim: the floor's edge overhangs as a moulded lip, the footing stands one block back
     * in rougher stone, and where the drop is deep an arch springs from pier to pier under the lip.
     */
    private void lip(int x, int z, int g, Direction out) {
        put(x, -2, z, stairs(h(x, -2, z, 90) < 0.75 ? Blocks.DEEPSLATE_BRICK_STAIRS : Blocks.DEEPSLATE_TILE_STAIRS, out.getOpposite(), Half.TOP));
        int depth = -2 - g;
        if (depth < 5) return;
        // The arch: haunches thick by the piers, thin at the crown, with an upturned stair on the soffit.
        double gap = pierGap(x, z);
        int haunch = gap < 1.6 ? 3 : gap < 2.3 ? 2 : 1;
        if (depth >= 9) haunch++;
        Direction toPier = towardPier(x, z, out);
        for (int i = 1; i <= haunch; i++) {
            int y = -2 - i;
            if (!airAt(x, y, z)) break;
            boolean soffit = i == haunch;
            put(x, y, z, soffit ? stairs(Blocks.DEEPSLATE_BRICK_STAIRS, toPier, Half.TOP)
                    : (h(x, y, z, 91) < 0.75 ? Blocks.DEEPSLATE_BRICKS : Blocks.CRACKED_DEEPSLATE_BRICKS).defaultBlockState());
        }
        // Glow lichen in the shadow of the arch, on the recessed wall behind it.
        int ly = -3 - haunch - (int) (h(x, 0, z, 92) * 3);
        if (h(x, 1, z, 93) < 0.3 && ly > g && airAt(x, ly, z))
            put(x, ly, z, Blocks.GLOW_LICHEN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(out.getOpposite()), true));
    }

    /** Ground this far (or more) below the floor is bridged: a vaulted deck on piers, open beneath, not a solid footing. */
    private static final int DEEP = 7;

    /**
     * The floor over a deep drop (a ravine, a hollow): a two-course deck on a grid of piers every four blocks, each
     * pier with corbels under the deck round it, so the space beneath reads as an undercroft seen through the arches.
     */
    private void undercroft(int x, int z) {
        put(x, -2, z, (h(x, -2, z, 96) < 0.6 ? Blocks.DEEPSLATE_BRICKS : Blocks.DEEPSLATE_TILES).defaultBlockState());
        if (Math.floorMod(x, 4) == 0 && Math.floorMod(z, 4) == 0) {
            put(x, -3, z, Blocks.CHISELED_DEEPSLATE.defaultBlockState());
            pierShaft(x, -4, z);
            return;
        }
        // A corbel beside a pier, stepping out under the deck toward it.
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int px = x + d.getStepX(), pz = z + d.getStepZ();
            if (Math.floorMod(px, 4) == 0 && Math.floorMod(pz, 4) == 0 && plaza(px, pz) && airAt(x, -3, z)) {
                put(x, -3, z, stairs(Blocks.DEEPSLATE_BRICK_STAIRS, d, Half.TOP));
                return;
            }
        }
    }

    /** Along the rim, the way to the nearer pier (the arch's soffit steps down toward it). */
    private Direction towardPier(int x, int z, Direction out) {
        Direction a = out.getClockWise(), b = out.getCounterClockWise();
        return pierGap(x + a.getStepX(), z + a.getStepZ()) < pierGap(x + b.getStepX(), z + b.getStepZ()) ? a : b;
    }

    /**
     * A pier under the rim: dressed stone to the ground, a chiselled block at the floor's edge, and a buttress of two
     * or three steps against it on the outside, each capped with a stair.
     */
    private void pier(int x, int z, int g, Direction out) {
        put(x, -2, z, Blocks.CHISELED_DEEPSLATE.defaultBlockState());
        pierShaft(x, -3, z);
        int steps = g <= -9 ? 3 : 2;
        for (int k = 1; k <= steps; k++) {
            int bx = x + out.getStepX() * k, bz = z + out.getStepZ() * k;
            if (!in(bx, bz) || plaza(bx, bz)) return;
            int top = -1 - 2 * k;
            int bg = ground(bx, bz);
            if (bg >= top) return;
            put(bx, top, bz, stairs(h(bx, top, bz, 94) < 0.7 ? Blocks.POLISHED_DEEPSLATE_STAIRS : Blocks.DEEPSLATE_TILE_STAIRS, out.getOpposite(), Half.BOTTOM));
            pierShaft(bx, top - 1, bz);
        }
    }

    /** A pier's shaft from {@code yTop} down to the ground: polished and tiled near the top, rougher toward the foot. */
    private void pierShaft(int x, int yTop, int z) {
        for (int y = yTop; y > yTop - 18; y--) {
            BlockState s = get(x, y, z);
            if (s == null || !s.isAir() && s.getFluidState().isEmpty() && s.isSolid()) return;
            double v = h(x, y, z, 95), low = Math.min(1, (yTop - y) / 6.0);
            Block b = v < 0.5 - 0.35 * low ? Blocks.POLISHED_DEEPSLATE : v < 0.75 - 0.2 * low ? Blocks.DEEPSLATE_TILES
                    : v < 0.9 ? Blocks.DEEPSLATE_BRICKS : Blocks.CRACKED_DEEPSLATE_TILES;
            put(x, y, z, b.defaultBlockState());
        }
    }

    /**
     * Fills down from {@code yTop} through air, fluid and plants to solid ground with rough deepslate footings: dressed
     * courses near the top, rubble and tuff toward the foot, a little moss where it meets the ground.
     */
    private void footing(int x, int yTop, int z) {
        for (int y = yTop; y > yTop - 18; y--) {
            BlockState s = get(x, y, z);
            if (s == null || !s.isAir() && s.getFluidState().isEmpty() && s.isSolid()) return;
            BlockState below = get(x, y - 1, z);
            boolean foot = below != null && !below.isAir() && below.getFluidState().isEmpty() && below.isSolid();
            double v = h(x, y, z, 21), low = Math.min(1, (yTop - y) / 5.0);
            Block b;
            if (y == yTop) b = v < 0.5 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_BRICKS;
            else if (foot && v < 0.3) b = Blocks.MOSSY_COBBLESTONE;
            else if (v < 0.2 + 0.35 * low) b = Blocks.COBBLED_DEEPSLATE;
            else if (v < 0.62) b = Blocks.DEEPSLATE_BRICKS;
            else if (v < 0.78) b = Blocks.CRACKED_DEEPSLATE_BRICKS;
            else if (v < 0.9) b = low > 0.5 ? Blocks.TUFF : Blocks.DEEPSLATE_TILES;
            else b = Blocks.POLISHED_TUFF;
            put(x, y, z, b.defaultBlockState());
        }
    }

    private BlockState floor(int x, int z) {
        double v = h(x, -1, z, 3), wear = 0.25 + 0.75 * noise(x, z, 5, 7);
        double d = Math.sqrt(x * x + z * z);
        if (variant == RING && d > 5.5) return (v < 0.6 ? Blocks.POLISHED_DEEPSLATE : v < 0.85 ? Blocks.DEEPSLATE_TILES : Blocks.CRACKED_DEEPSLATE_TILES).defaultBlockState();
        if (variant == HENGE) {
            if (v < 0.3 * wear) return Blocks.MOSS_BLOCK.defaultBlockState();
            if (v < 0.55) return (v < 0.42 ? Blocks.TUFF_BRICKS : Blocks.POLISHED_TUFF).defaultBlockState();
        }
        if (variant == CHAPEL && Math.abs(x) <= 1 && z > -1) return (v < 0.7 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_TILES).defaultBlockState(); // the aisle
        if (v < 0.12 * wear) return Blocks.COBBLED_DEEPSLATE.defaultBlockState();
        if (v < 0.30 * wear + 0.08) return Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState();
        if (v < 0.62) return Blocks.DEEPSLATE_TILES.defaultBlockState();
        if (v < 0.80) return Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        if (v < 0.90) return Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
        return Blocks.POLISHED_DEEPSLATE.defaultBlockState();
    }

    /** Ground around the floor: rubble, a fringe of sculk and moss, worn paving where the old paths ran. */
    private void apron(int x, int z, int g) {
        if (Math.abs(g) > 6 || wet(x, z)) return;
        BlockState top = get(x, g, z);
        if (top == null || !top.isSolid()) return;
        double d = Math.sqrt(x * x + z * z), v = h(x, g, z, 5), n = noise(x, z, 3, 9);
        boolean path = variant != CHAPEL && Math.abs(x) <= 1 && z > 0 || variant == CHAPEL && Math.abs(x) <= 1 && z > 7;
        if (path && v < 0.7 - 0.05 * Math.abs(z)) {
            put(x, g, z, (v < 0.3 ? Blocks.DEEPSLATE_TILES : v < 0.5 ? Blocks.COBBLED_DEEPSLATE : Blocks.CRACKED_DEEPSLATE_TILES).defaultBlockState());
            return;
        }
        double reach = Math.max(0, 1 - (d - 6) / 5);
        if (n * reach > 0.42) {
            put(x, g, z, (v < 0.65 ? Blocks.SCULK : Blocks.MOSS_BLOCK).defaultBlockState());
            if (v > 0.8 && airAt(x, g + 1, z)) put(x, g + 1, z, Blocks.MOSS_CARPET.defaultBlockState());
            return;
        }
        if (v < 0.16 * reach && airAt(x, g + 1, z)) {
            double w = h(x, g + 1, z, 6);
            put(x, g + 1, z, w < 0.35 ? slab(Blocks.COBBLED_DEEPSLATE_SLAB) : w < 0.6 ? slab(Blocks.DEEPSLATE_TILE_SLAB)
                    : w < 0.8 ? Blocks.COBBLED_DEEPSLATE.defaultBlockState() : stairs(Blocks.DEEPSLATE_BRICK_STAIRS, Direction.from2DDataValue((int) (w * 40) & 3), Half.BOTTOM));
        } else if (v > 1 - 0.18 * reach && airAt(x, g + 1, z)) {
            put(x, g + 1, z, vein(Direction.DOWN));
        }
    }

    private BlockState rubbleWall(int x, int y, int z) {
        double v = h(x, y, z, 8);
        return (v < 0.4 ? Blocks.COBBLED_DEEPSLATE : v < 0.7 ? Blocks.DEEPSLATE_BRICKS : v < 0.85 ? Blocks.CRACKED_DEEPSLATE_BRICKS : Blocks.MOSSY_COBBLESTONE).defaultBlockState();
    }

    private BlockState capstone(int x, int y, int z) {
        double v = h(x, y, z, 10);
        return v < 0.45 ? slab(Blocks.DEEPSLATE_BRICK_SLAB) : v < 0.7 ? Blocks.MOSS_BLOCK.defaultBlockState() : Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState();
    }

    // ---- the dais and the bloom ----

    /** Three tiers: a slab ring, a stair ring, and a 3×3 top with the altar on reinforced deepslate. */
    private void dais(int ax, int az) {
        for (int dx = -3; dx <= 3; dx++)
            for (int dz = -3; dz <= 3; dz++) {
                int x = ax + dx, z = az + dz, c = Math.max(Math.abs(dx), Math.abs(dz));
                if (!plaza(x, z) || occupied(x, z)) continue;
                if (c == 3) {
                    if (h(x, 0, z, 12) < 0.85) put(x, 0, z, slab(variant == HENGE ? Blocks.TUFF_BRICK_SLAB : Blocks.POLISHED_DEEPSLATE_SLAB));
                } else if (c == 2) {
                    if (Math.abs(dx) == 2 && Math.abs(dz) == 2) {
                        put(x, 0, z, Blocks.CHISELED_DEEPSLATE.defaultBlockState());
                        put(x, 1, z, candle(x, z));
                    } else {
                        Direction toCentre = Math.abs(dx) == 2 ? (dx > 0 ? Direction.WEST : Direction.EAST) : (dz > 0 ? Direction.NORTH : Direction.SOUTH);
                        put(x, 0, z, stairs(h(x, 0, z, 13) < 0.2 ? Blocks.DEEPSLATE_TILE_STAIRS : Blocks.POLISHED_DEEPSLATE_STAIRS, toCentre, Half.BOTTOM));
                    }
                } else {
                    put(x, 0, z, (c == 0 ? Blocks.REINFORCED_DEEPSLATE : h(x, 0, z, 14) < 0.7 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_TILES).defaultBlockState());
                    for (int y = 1; y <= 3; y++) put(x, y, z, Blocks.AIR.defaultBlockState());
                }
            }
        put(ax, 1, az, ModRift.XP_ALTAR.get().defaultBlockState());
    }

    /**
     * Sculk spreading from the dais over the floor: at least three repairs' fuel (and never fewer than twelve) within
     * the altar's reach, then a fringe of veins. The cells and their order depend only on the piece, never on the chunk.
     */
    private void sculk(int ax, int az) {
        int reach = Math.min(EndOverhaulConfig.altarRadius(), 6);
        int want = Math.max(3 * EndOverhaulConfig.altarSculkCost(), 12) + 6 + (int) (rand(31) * 10);
        record Cell(int x, int z, double key) {}
        List<Cell> cells = new ArrayList<>();
        for (int dx = -reach; dx <= reach; dx++)
            for (int dz = -reach; dz <= reach; dz++) {
                int x = ax + dx, z = az + dz;
                if (dx == 0 && dz == 0 || !plaza(x, z) || occupied(x, z)) continue;
                double hidden = Math.max(Math.abs(dx), Math.abs(dz)) <= 2 ? 4 : 0; // under the dais: used last
                cells.add(new Cell(x, z, Math.sqrt(dx * dx + dz * dz) + 3.0 * noise(x, z, 2, 17) + hidden));
            }
        cells.sort(Comparator.comparingDouble(Cell::key));
        if (EndOverhaulConfig.altarRadius() < 2) {
            // The floor is two below the altar, out of so short a reach: the dais top round it takes the bloom instead.
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) if (dx != 0 || dz != 0) put(ax + dx, 0, az + dz, Blocks.SCULK.defaultBlockState());
        }
        boolean[][] bloom = new boolean[2 * R + 3][2 * R + 3];
        for (int i = 0; i < Math.min(want, cells.size()); i++) {
            Cell c = cells.get(i);
            put(c.x(), -1, c.z(), Blocks.SCULK.defaultBlockState());
            bloom[c.x() + R + 1][c.z() + R + 1] = true;
        }
        for (int x = -R + 1; x < R; x++)
            for (int z = -R + 1; z < R; z++) {
                if (bloom[x + R + 1][z + R + 1] || !plaza(x, z) || !in(x, z) || !airAt(x, 0, z)) continue;
                int near = 0;
                for (Direction d : Direction.Plane.HORIZONTAL) if (bloom[x + d.getStepX() + R + 1][z + d.getStepZ() + R + 1]) near++;
                double v = h(x, 0, z, 18);
                if (near > 0 && v < 0.35 + 0.2 * near) put(x, 0, z, v < 0.06 ? Blocks.SCULK_SENSOR.defaultBlockState() : vein(Direction.DOWN));
            }
    }

    // ---- variant: the ring of pillars ----

    private static final int[][] RING_PILLARS = new int[8][];
    static {
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4 + Math.PI / 8;
            RING_PILLARS[k] = new int[] {(int) Math.round(Math.cos(a) * 6), (int) Math.round(Math.sin(a) * 6)};
        }
    }

    private int[][] ringPillars() {
        return RING_PILLARS;
    }

    private void ring() {
        for (int k = 0; k < 8; k++) {
            int x = RING_PILLARS[k][0], z = RING_PILLARS[k][1];
            double v = rand(40 + k);
            int h = v < 0.3 ? 6 : 1 + (int) (v * 5);
            put(x, 0, z, Blocks.CHISELED_DEEPSLATE.defaultBlockState());
            for (int y = 1; y < h; y++) put(x, y, z, pillar(x, y, z));
            if (h >= 6) {
                put(x, h, z, Blocks.CHISELED_DEEPSLATE.defaultBlockState());
                put(x, h + 1, z, slab(Blocks.DEEPSLATE_TILE_SLAB));
                if (h(x, 7, z, 41) < 0.6) put(x, h + 1, z, candle(x, z));
            } else {
                put(x, h, z, h(x, h, z, 43) < 0.5 ? Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState() : slab(Blocks.COBBLED_DEEPSLATE_SLAB));
                // The rest of the shaft lies where it fell, outward, as a run of pillar blocks.
                int dx = Math.abs(x) >= Math.abs(z) ? Integer.signum(x) : 0, dz = dx == 0 ? Integer.signum(z) : 0;
                fallen(x + 2 * dx, z + 2 * dz, dx, dz, 6 - h, Blocks.DEEPSLATE);
            }
            // Rubble at the foot.
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int fx = x + d.getStepX(), fz = z + d.getStepZ();
                if (plaza(fx, fz) && !occupied(fx, fz) && h(fx, 0, fz, 44) < (h >= 6 ? 0.15 : 0.45) && airAt(fx, 0, fz))
                    put(fx, 0, fz, h(fx, 0, fz, 45) < 0.5 ? slab(Blocks.COBBLED_DEEPSLATE_SLAB) : slab(Blocks.DEEPSLATE_TILE_SLAB));
            }
        }
        // A threshold of two posts and a fallen lintel where the path meets the ring.
        for (int s : new int[] {-2, 2}) {
            if (!in(s, 8) || wet(s, 8)) continue;
            int g = Math.min(ground(s, 8), 0), hh = s < 0 ? 4 : 2;
            footing(s, g, 8);
            put(s, g + 1, 8, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            for (int y = g + 2; y < g + 1 + hh; y++) put(s, y, 8, pillar(s, y, 8));
            put(s, g + 1 + hh, 8, stairs(Blocks.DEEPSLATE_BRICK_STAIRS, s < 0 ? Direction.WEST : Direction.EAST, Half.BOTTOM));
        }
        fallen(1, 10, 1, 0, 4, Blocks.POLISHED_BASALT);
    }

    /** A shaft block: whole deepslate, now and then cracked bricks where the facing has spalled. */
    private BlockState pillar(int x, int y, int z) {
        double v = h(x, y, z, 46);
        return v < 0.7 ? Blocks.DEEPSLATE.defaultBlockState() : v < 0.9 ? Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState() : Blocks.POLISHED_DEEPSLATE.defaultBlockState();
    }

    /** A toppled run lying on the ground from (x, z) along (dx, dz): pillar blocks on their side, broken where the ground drops. */
    private void fallen(int x, int z, int dx, int dz, int len, Block block) {
        for (int i = 0; i < len; i++) {
            int px = x + dx * i, pz = z + dz * i;
            if (Math.abs(px) > R || Math.abs(pz + shift()) > R || !in(px, pz) || plaza(px, pz) || wet(px, pz)) continue;
            int g = ground(px, pz);
            if (Math.abs(g) > 5 || h(px, g, pz, 47 + i) < 0.12) continue;
            BlockState s = block.defaultBlockState();
            if (s.hasProperty(RotatedPillarBlock.AXIS)) s = s.setValue(RotatedPillarBlock.AXIS, dx != 0 ? Direction.Axis.X : Direction.Axis.Z);
            put(px, g + 1, pz, s);
        }
    }

    // ---- variant: the roofless chapel ----

    private void chapel() {
        // Two breaches along the walls, where the roof fell in and took the wall with it.
        double b1 = rand(50) * 44, b2 = (rand(51) * 0.5 + 0.25) * 44 + b1;
        double w1 = 2 + rand(52) * 3, w2 = 2 + rand(53) * 3, d1 = 2 + rand(54) * 3, d2 = 1 + rand(55) * 3;
        for (int x = -5; x <= 5; x++)
            for (int z = -6; z <= 6; z++) {
                if (Math.abs(x) != 5 && Math.abs(z) != 6) continue;
                boolean corner = Math.abs(x) == 5 && Math.abs(z) == 6;
                double t = perimeter(x, z);
                double drop = Math.max(breach(t, b1, w1, d1), breach(t, b2 % 44, w2, d2)) + 0.9 * h((int) Math.floor(t / 3), 9, 0, 56);
                boolean front = z == 6 && Math.abs(x) <= 2;
                int h = corner ? 6 : Math.max(front ? 4 : 1, (int) Math.round(5 - drop));
                for (int y = 0; y < h; y++) put(x, y, z, y == 0 || corner ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : wall(x, y, z));
                if (corner) {
                    put(x, 6, z, slab(Blocks.DEEPSLATE_TILE_SLAB));
                } else if (h >= 5) {
                    put(x, h, z, slab(Blocks.DEEPSLATE_BRICK_SLAB));
                } else {
                    double v = h(x, h, z, 57);
                    if (v < 0.4) put(x, h, z, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
                    else if (v < 0.65) put(x, h, z, slab(Blocks.COBBLED_DEEPSLATE_SLAB));
                    // What fell lies at the foot of the break, inside and out.
                    if (5 - h >= 2) {
                        int ix = Math.abs(x) == 5 ? x - Integer.signum(x) : x, iz = Math.abs(z) == 6 ? z - Integer.signum(z) : z;
                        heap(ix, iz, 5 - h);
                        int ox = Math.abs(x) == 5 ? x + Integer.signum(x) : x, oz = Math.abs(z) == 6 ? z + Integer.signum(z) : z;
                        if (!plaza(ox, oz)) groundRubble(ox, oz);
                    }
                }
                footing(x, -2, z);
            }
        // The door: an opening three wide under a stair arch with a keystone.
        for (int x = -1; x <= 1; x++)
            for (int y = 0; y <= 2; y++) put(x, y, 6, Blocks.AIR.defaultBlockState());
        put(-1, 3, 6, stairs(Blocks.DEEPSLATE_BRICK_STAIRS, Direction.EAST, Half.TOP));
        put(1, 3, 6, stairs(Blocks.DEEPSLATE_BRICK_STAIRS, Direction.WEST, Half.TOP));
        put(0, 3, 6, Blocks.CHISELED_DEEPSLATE.defaultBlockState());
        // Side windows with sills and lintels, a candle burning low in some.
        for (int s : new int[] {-5, 5})
            for (int z : new int[] {-2, 2}) {
                if (!(get(s, 4, z) instanceof BlockState above) || above.isAir()) continue;
                put(s, 2, z, Blocks.AIR.defaultBlockState());
                put(s, 3, z, Blocks.AIR.defaultBlockState());
                if (h(s, 2, z, 58) < 0.5) put(s, 2, z, candle(s, z));
            }
        // Buttresses outside the long walls, a soul lantern on two of them.
        for (int s : new int[] {-6, 6})
            for (int z : new int[] {-3, 1}) {
                footing(s, -1, z);
                put(s, -1, z, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                int bh = 2 + (int) (h(s, 0, z, 59) * 2);
                for (int y = 0; y < bh; y++) put(s, y, z, wall(s, y, z));
                put(s, bh, z, stairs(Blocks.DEEPSLATE_BRICK_STAIRS, s < 0 ? Direction.EAST : Direction.WEST, Half.BOTTOM));
                if (z == 1 && h(s, 1, z, 60) < 0.7) put(s, bh + 1, z, Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
            }
        // Rafter stubs where the long walls still stand full height.
        for (int s : new int[] {-4, 4})
            for (int z : new int[] {-3, 0, 3})
                if (get(s + Integer.signum(s), 4, z) instanceof BlockState w && w.isSolid())
                    put(s, 4, z, stairs(Blocks.DEEPSLATE_TILE_STAIRS, s < 0 ? Direction.WEST : Direction.EAST, Half.TOP));
        // The back wall behind the altar: a polished reredos with a carved centre.
        for (int x = -1; x <= 1; x++)
            for (int y = 1; y <= 4; y++)
                if (get(x, y, -6) instanceof BlockState b && !b.isAir()) put(x, y, -6, (x == 0 && y == 3 ? Blocks.CHISELED_DEEPSLATE : Blocks.POLISHED_DEEPSLATE).defaultBlockState());
        // Pews in two ranks, some gone, some knocked over.
        for (int z : new int[] {0, 2, 4})
            for (int x : new int[] {-3, -2, 2, 3}) {
                double v = h(x, 0, z, 61);
                if (v < 0.65) put(x, 0, z, stairs(Blocks.DEEPSLATE_BRICK_STAIRS, Direction.SOUTH, Half.BOTTOM));
                else if (v < 0.8) put(x, 0, z, slab(Blocks.DEEPSLATE_BRICK_SLAB));
            }
    }

    private BlockState wall(int x, int y, int z) {
        double v = h(x, y, z, 62), n = noise(x + z, y, 3, 63);
        if (v < 0.15 + 0.2 * n) return Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
        if (v < 0.55) return Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        if (v < 0.75) return Blocks.DEEPSLATE_TILES.defaultBlockState();
        if (v < 0.87) return Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState();
        return Blocks.COBBLED_DEEPSLATE.defaultBlockState();
    }

    /** Distance along the chapel's wall, 0..44, counter-clockwise from the front left corner. */
    private static double perimeter(int x, int z) {
        if (z == 6) return x + 5;
        if (x == 5) return 10 + (6 - z);
        if (z == -6) return 22 + (5 - x);
        return 32 + (z + 6);
    }

    private static double breach(double t, double centre, double width, double depth) {
        double d = Math.abs(t - centre);
        d = Math.min(d, 44 - d);
        return Math.max(0, depth * (1 - d / width));
    }

    /** A heap of fallen stone on the floor around local (x, z), about {@code size} blocks of it. */
    private void heap(int x, int z, int size) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                int px = x + dx, pz = z + dz;
                if (!plaza(px, pz) || occupied(px, pz) || !airAt(px, 0, pz)) continue;
                double v = h(px, 0, pz, 64);
                if (v > 0.25 + 0.15 * size - 0.25 * (Math.abs(dx) + Math.abs(dz))) continue;
                put(px, 0, pz, v < 0.2 && dx == 0 && dz == 0 ? Blocks.COBBLED_DEEPSLATE.defaultBlockState()
                        : v < 0.5 ? slab(Blocks.COBBLED_DEEPSLATE_SLAB) : slab(Blocks.DEEPSLATE_BRICK_SLAB));
            }
    }

    private void groundRubble(int x, int z) {
        if (!in(x, z) || wet(x, z)) return;
        int g = ground(x, z);
        if (Math.abs(g) > 4 || !airAt(x, g + 1, z)) return;
        put(x, g + 1, z, h(x, g, z, 65) < 0.5 ? Blocks.COBBLED_DEEPSLATE.defaultBlockState() : slab(Blocks.COBBLED_DEEPSLATE_SLAB));
    }

    // ---- variant: the henge ----

    private void henge() {
        int n = 7 + (int) (rand(70) * 3);
        double turn = rand(71) * Math.PI * 2;
        for (int k = 0; k < n; k++) {
            double a = turn + k * 2 * Math.PI / n + (rand(72 + k) - 0.5) * 0.35;
            double ca = Math.cos(a), sa = Math.sin(a);
            int x = (int) Math.round(ca * 8), z = (int) Math.round(sa * 8);
            int dx = Math.abs(ca) >= Math.abs(sa) ? (ca > 0 ? 1 : -1) : 0, dz = dx == 0 ? (sa > 0 ? 1 : -1) : 0;
            double v = rand(90 + k);
            int h = 3 + (int) (rand(110 + k) * 4);
            Block stone = v < 0.35 ? Blocks.TUFF : v < 0.7 ? Blocks.DEEPSLATE : Blocks.POLISHED_TUFF;
            if (v > 0.8 && k != 0) {
                fallen(x, z, dx, dz, h, Blocks.DEEPSLATE);
                continue;
            }
            boolean wide = rand(130 + k) < 0.5;
            int tx = dz != 0 ? 1 : 0, tz = dx != 0 ? 1 : 0; // along the ring
            stone(x, z, h, stone, rand(150 + k) < 0.4 ? dx : 0, rand(150 + k) < 0.4 ? dz : 0);
            if (wide) stone(x + tx, z + tz, h - 1, stone, 0, 0);
        }
        // Moss and tuff where the circle's floor has sunk.
        for (int x = -6; x <= 6; x++)
            for (int z = -6; z <= 6; z++)
                if (plaza(x, z) && h(x, 0, z, 75) < 0.08 && airAt(x, 0, z)) put(x, 0, z, Blocks.MOSS_CARPET.defaultBlockState());
    }

    /** One standing stone on the ground at local (x, z), its top two blocks leaning by (lx, lz) if given. */
    private void stone(int x, int z, int h, Block block, int lx, int lz) {
        if (!in(x, z) || wet(x, z)) return;
        int g = plaza(x, z) ? -1 : ground(x, z);
        if (Math.abs(g) > 5) return;
        footing(x, g - 1, z);
        for (int i = 1; i <= h; i++) {
            boolean lean = (lx != 0 || lz != 0) && i > h - 2;
            int px = lean ? x + lx : x, pz = lean ? z + lz : z;
            BlockState s = i == h ? (block == Blocks.DEEPSLATE ? Blocks.CHISELED_DEEPSLATE : Blocks.CHISELED_TUFF).defaultBlockState() : block.defaultBlockState();
            if (lean && i == h - 1) put(x, g + i, z, stairs(Blocks.TUFF_STAIRS, lx > 0 ? Direction.WEST : lx < 0 ? Direction.EAST : lz > 0 ? Direction.NORTH : Direction.SOUTH, Half.TOP));
            put(px, g + i, pz, s);
        }
        if (h(x, h, z, 76) < 0.35) put(x, g + h + 1, z, Blocks.MOSS_CARPET.defaultBlockState());
    }

    // ---- local coordinates, turned ----

    /** The chapel's local frame is moved back three so its altar, like the others', stands on the structure's centre. */
    private int shift() {
        return variant == CHAPEL ? 3 : 0;
    }

    private int wx(int x, int z) {
        z += shift();
        return switch (rot) {
            case 1 -> -z;
            case 2 -> -x;
            case 3 -> z;
            default -> x;
        };
    }

    private int wz(int x, int z) {
        z += shift();
        return switch (rot) {
            case 1 -> x;
            case 2 -> -z;
            case 3 -> -x;
            default -> z;
        };
    }

    private static final Rotation[] TURNS = {Rotation.NONE, Rotation.CLOCKWISE_90, Rotation.CLOCKWISE_180, Rotation.COUNTERCLOCKWISE_90};

    private void put(int x, int y, int z, BlockState s) {
        set(wx(x, z), y, wz(x, z), s.rotate(TURNS[rot]));
    }

    /** The block at local (x, y, z), or null outside the chunk being built. */
    private BlockState get(int x, int y, int z) {
        int ax = wx(x, z), az = wz(x, z);
        return inClip(ax, y, az) ? level().getBlockState(at(ax, y, az)) : null;
    }

    private boolean airAt(int x, int y, int z) {
        BlockState s = get(x, y, z);
        return s != null && (s.isAir() || s.canBeReplaced() && s.getFluidState().isEmpty());
    }

    private boolean in(int x, int z) {
        return inClip(wx(x, z), 0, wz(x, z));
    }

    /**
     * The top of the ground at local (x, z), relative to the floor's standing level. Only call inside the clip. The
     * world-gen heightmap also sees what neighbouring chunks' trees have already put here, so it steps down through
     * logs, leaves and plants to the terrain, which is the same whichever chunk was decorated first.
     */
    private int ground(int x, int z) {
        BlockPos p = at(wx(x, z), 0, wz(x, z));
        int y = level().getHeight(Heightmap.Types.OCEAN_FLOOR_WG, p.getX(), p.getZ()) - 1;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(p.getX(), y, p.getZ());
        for (int i = 0; i < 32 && y > level().getMinBuildHeight(); i++, y--) {
            BlockState s = level().getBlockState(m.setY(y));
            if (!(s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES) || s.canBeReplaced() || s.is(io.github.rowena151.endoverhaul.registry.ModPatchBiomes.DUSKCAP_STEM.get()) || s.is(Blocks.MUSHROOM_STEM)
                    || s.is(Blocks.BROWN_MUSHROOM_BLOCK) || s.is(Blocks.RED_MUSHROOM_BLOCK) || s.is(Blocks.BEE_NEST))) break;
        }
        return y - origin.getY();
    }

    private boolean wet(int x, int z) {
        BlockPos p = at(wx(x, z), 0, wz(x, z));
        return level().getHeight(Heightmap.Types.WORLD_SURFACE_WG, p.getX(), p.getZ()) > level().getHeight(Heightmap.Types.OCEAN_FLOOR_WG, p.getX(), p.getZ());
    }

    // ---- randomness and states ----

    private double h(int x, int y, int z, int salt) {
        return rand(salt * 0x2545F491 ^ x * 73856093 ^ y * 19349663 ^ z * 83492791);
    }

    /** Smooth value noise over local (x, z) on a lattice of {@code cell} blocks, 0..1. */
    private double noise(int x, int z, int cell, int salt) {
        int gx = Math.floorDiv(x, cell), gz = Math.floorDiv(z, cell);
        double fx = (x - gx * cell) / (double) cell, fz = (z - gz * cell) / (double) cell;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = h(gx, 0, gz, salt), b = h(gx + 1, 0, gz, salt), c = h(gx, 0, gz + 1, salt), d = h(gx + 1, 0, gz + 1, salt);
        return (a + (b - a) * fx) * (1 - fz) + (c + (d - c) * fx) * fz;
    }

    private BlockState candle(int x, int z) {
        return Blocks.CYAN_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 1 + (int) (h(x, 1, z, 80) * 4)).setValue(CandleBlock.LIT, h(x, 2, z, 81) < 0.7);
    }

    private static BlockState slab(Block b) {
        return b.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
    }

    private static BlockState stairs(Block b, Direction facing, Half half) {
        return b.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, half);
    }

    private static BlockState vein(Direction face) {
        return Blocks.SCULK_VEIN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(face), true);
    }
}
