package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.dungeon.ArenaStyle;
import io.github.rowena151.endoverhaul.dungeon.TrialVaultBlock;
import io.github.rowena151.endoverhaul.registry.ModDungeons;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModGravity;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.rift.RiftExtras;
import io.github.rowena151.endoverhaul.shelf.CrystalShelfFeature;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * An offshoot dungeon's island (change plan, Dec 21): the far end of a satellite's {@link RiftExtras.Kind#DUNGEON} gate.
 * An arena of about radius {@code dungeons.islandRadius} on its own knot of End Stone (founded down to the ground where
 * there is any), set into its island rather than stamped on it: a ragged outline ({@code dungeons.arenaEdgeWobble}), a
 * floor worn toward its rim ({@code arenaWear}), and a rim of terraces ({@code arenaSkirt}, {@code arenaTerraceStep})
 * that step down (or cut up) to the island's own ground, read from the generator's noise when the piece is planned
 * ({@link Ground}), or crumble off as a lip over the void; rubble and the biome's dressing on the rim
 * ({@code arenaRubble}); a ring of pillars with end rods, some broken with their tops fallen ({@code arenaBrokenPillars});
 * an entry arch from the gate; the Trial Core on a dais in the middle, the Trial Vault facing it across the floor, and the
 * gate home floating on a plate at the arena's near rim, exactly at the gate's planned far point (a free-standing arena,
 * {@link io.github.rowena151.endoverhaul.worldgen.WildDungeonSites}, has the way in and no gate). Its look follows the
 * ground it stands on, or the cave beside it ({@link ArenaStyle}, {@link ArenaDressing}), and the Trial Core is told that
 * ground, so its waves and loot ({@code dungeon_themes}) are always the look's own.
 *
 * <p>Built through the piece's clipped setter, so it is safe in parallel world generation. Origin: the arena floor's middle.
 */
public class DungeonIslandPiece extends BuildPiece {
    /** The stone of an arena, by the biome it stands in. */
    public enum Palette {
        SLATE, OBSIDIAN, PURPUR, FIRST, CHORUS;

        public static Palette of(String biome) {
            return switch (biome) {
                case "endoverhaul:obsidian_wastes" -> OBSIDIAN;
                case "endoverhaul:crystal_shelf", "endoverhaul:inverted_shelf", "endoverhaul:void_kelp_forest" -> PURPUR;
                case "endoverhaul:first_margin", "endoverhaul:ribbons" -> FIRST;
                case "endoverhaul:chorus_grove", "endoverhaul:duskcap_forest", "endoverhaul:breath_fen" -> CHORUS;
                default -> SLATE;
            };
        }
    }

    private final UUID pair;
    private final String ref;
    private final int radius, gateX, gateZ;
    private final boolean floating;
    private final Palette palette;
    /** The island's own ground round the arena ({@link Ground}), from the generator's noise when the piece was planned. */
    private final Ground ground;
    /** The look it is built in, and whether the dragon's life reached here when the world was made (its lamps, the hive or the geode). */
    private final ArenaStyle style;
    private final boolean alive;

    /**
     * The ground round an arena: the top solid y of the generator's base terrain (no features, no structures), sampled every
     * {@code step} blocks over a square of half-width {@code extent} round the arena's middle, read back by bilinear
     * blend; {@link #NONE} (MIN_VALUE) where a column is void. Taken from the generator's noise when the piece is planned,
     * so building it never reads a neighbouring chunk (C2ME safe) and every chunk sees the same ground.
     */
    public record Ground(int extent, int step, int[] tops) {
        public static final int NONE = Integer.MIN_VALUE;

        /** No ground known: every column reads {@code y}. */
        public static Ground flat(int y) {
            return new Ground(0, 1, new int[] {y});
        }

        /** Samples the base terrain round (cx, cz); a column whose top is within 10 of the bottom of the world, or a deep-layer slab, is void. */
        public static Ground sample(net.minecraft.world.level.chunk.ChunkGenerator gen, net.minecraft.world.level.LevelHeightAccessor h,
                net.minecraft.world.level.levelgen.RandomState rs, int cx, int cz, int extent, int step) {
            int n = extent * 2 / step + 1;
            int[] tops = new int[n * n];
            for (int i = 0; i < n; i++)
                for (int j = 0; j < n; j++) {
                    int y = gen.getBaseHeight(cx - extent + i * step, cz - extent + j * step, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, h, rs);
                    // the deep layer's slabs are void here too (RiftOutpostStructure.groundFloor)
                    tops[i * n + j] = y > Math.max(h.getMinBuildHeight() + 10, io.github.rowena151.endoverhaul.config.UnderConfig.biomeTop()) ? y - 1 : NONE;
                }
            return new Ground(extent, step, tops);
        }

        /** The ground's top y at piece-local column (x, z) (blended), or {@link #NONE} where it is void there. */
        public int at(int x, int z) {
            if (tops.length == 1) return tops[0];
            int n = extent * 2 / step + 1;
            double fx = Math.max(0, Math.min(n - 1, (x + extent) / (double) step)), fz = Math.max(0, Math.min(n - 1, (z + extent) / (double) step));
            int i = Math.min(n - 2, (int) fx), j = Math.min(n - 2, (int) fz);
            double u = fx - i, v = fz - j;
            int a = tops[i * n + j], b = tops[(i + 1) * n + j], c = tops[i * n + j + 1], d = tops[(i + 1) * n + j + 1];
            if (a == NONE || b == NONE || c == NONE || d == NONE) {
                // Void at a corner: the nearest corner decides (a ragged island edge, not a smeared one).
                int near = u < 0.5 ? (v < 0.5 ? a : c) : (v < 0.5 ? b : d);
                return near;
            }
            return (int) Math.round((a * (1 - u) + b * u) * (1 - v) + (c * (1 - u) + d * u) * v);
        }
    }

    /** {@code gateX, gateZ} are the gate's piece-local column (on the near rim); {@code ground}: the island's ground round it. */
    public DungeonIslandPiece(BlockPos origin, long seed, RiftExtras.Extra x, int radius, int gateX, int gateZ, boolean floating, Palette palette, Ground ground) {
        this(origin, seed, x, radius, gateX, gateZ, floating, palette, ground, ArenaStyle.WAYFARER, true);
    }

    /** As above in a look of its own; {@code x} null: a free-standing arena, {@code gateX, gateZ} where its way in stands. */
    public DungeonIslandPiece(BlockPos origin, long seed, RiftExtras.Extra x, int radius, int gateX, int gateZ, boolean floating, Palette palette, Ground ground,
            ArenaStyle style, boolean alive) {
        super(ModDungeons.DUNGEON_ISLAND_PIECE.get(), origin, seed, new BoundingBox(origin.getX() - reach(radius), origin.getY() - 26, origin.getZ() - reach(radius),
                origin.getX() + reach(radius), origin.getY() + DungeonConfig.arenaDressingHeight() + 1, origin.getZ() + reach(radius)));
        this.pair = x == null ? null : x.pair(seed);
        this.ref = x == null ? "" : x.ref();
        this.style = style;
        this.alive = alive;
        this.radius = radius;
        this.gateX = gateX;
        this.gateZ = gateZ;
        this.floating = floating;
        this.palette = palette;
        this.ground = ground == null ? Ground.flat(origin.getY() - 1) : ground;
    }

    /** How far from its middle an arena of {@code radius} may build: its ragged outline and its rim's terraces. */
    public static int reach(int radius) {
        return (int) Math.ceil(radius * (1 + DungeonConfig.arenaEdgeWobble()) + DungeonConfig.arenaSkirt() * 1.35) + 3;
    }

    public DungeonIslandPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModDungeons.DUNGEON_ISLAND_PIECE.get(), tag);
        this.pair = tag.hasUUID("pair") ? tag.getUUID("pair") : null;
        this.style = ArenaStyle.of(tag.getString("style"));
        this.alive = tag.getBoolean("alive");
        this.ref = tag.getString("ref");
        this.radius = tag.getInt("radius");
        this.gateX = tag.getInt("gx");
        this.gateZ = tag.getInt("gz");
        this.floating = tag.getBoolean("floating");
        Palette p;
        try {
            p = Palette.valueOf(tag.getString("palette"));
        } catch (IllegalArgumentException e) {
            p = Palette.SLATE;
        }
        this.palette = p;
        int[] tops = tag.getIntArray("ground");
        this.ground = tops.length == 0 ? Ground.flat(origin.getY() - 1) : new Ground(tag.getInt("gext"), Math.max(1, tag.getInt("gstep")), tops);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        if (pair != null) tag.putUUID("pair", pair);
        tag.putString("style", style.ground());
        tag.putBoolean("alive", alive);
        tag.putString("ref", ref);
        tag.putInt("radius", radius);
        tag.putInt("gx", gateX);
        tag.putInt("gz", gateZ);
        tag.putBoolean("floating", floating);
        tag.putString("palette", palette.name());
        tag.putIntArray("ground", ground.tops());
        tag.putInt("gext", ground.extent());
        tag.putInt("gstep", ground.step());
    }

    private static BlockState b(Block block) {
        return block.defaultBlockState();
    }

    /** Floor, accent (rings and dais) and pillar stone of the palette. */
    private BlockState[] stones() {
        return switch (palette) {
            case OBSIDIAN -> new BlockState[] {b(Blocks.OBSIDIAN), b(ModGround.POLISHED_VOID_SLATE.get()), b(Blocks.CRYING_OBSIDIAN)};
            case PURPUR -> new BlockState[] {b(Blocks.PURPUR_BLOCK), b(ModGround.VOID_SLATE_TILES.get()), b(Blocks.PURPUR_PILLAR)};
            case FIRST -> new BlockState[] {b(Blocks.END_STONE_BRICKS), b(ModEndStone.CHISELED_END_STONE_BRICKS.get()), b(Blocks.PURPUR_PILLAR)};
            case CHORUS -> new BlockState[] {b(ModEndStone.MOSSY_END_STONE_BRICKS.get()), b(Blocks.END_STONE_BRICKS), b(ModGround.VOID_SLATE_BRICKS.get())};
            default -> new BlockState[] {b(ModGround.VOID_SLATE_TILES.get()), b(ModGround.POLISHED_VOID_SLATE.get()), b(ModGround.VOID_SLATE_BRICKS.get())};
        };
    }

    /** The palette's worn floor: what a floor block turns into where the arena has crumbled (cracked, cobbled, grown over). */
    private BlockState[] worn() {
        return switch (palette) {
            case OBSIDIAN -> new BlockState[] {b(ModGround.COBBLED_VOID_SLATE.get()), b(Blocks.OBSIDIAN), b(ModGround.CRUSTED_END_STONE.get())};
            case PURPUR -> new BlockState[] {b(Blocks.PURPUR_PILLAR), b(ModEndStone.CRACKED_END_STONE_BRICKS.get()), b(Blocks.END_STONE)};
            case FIRST -> new BlockState[] {b(ModEndStone.CRACKED_END_STONE_BRICKS.get()), b(ModEndStone.END_COBBLESTONE.get()), b(Blocks.END_STONE)};
            case CHORUS -> new BlockState[] {b(ModEndStone.MOSSY_END_COBBLESTONE.get()), b(ModGround.CHORUS_LOAM.get()), b(Blocks.END_STONE)};
            default -> new BlockState[] {b(ModGround.COBBLED_VOID_SLATE.get()), b(ModEndStone.END_COBBLESTONE.get()), b(Blocks.END_STONE)};
        };
    }

    /** The palette's rubble lying on the rim: a slab of its stone, a loose block, a little of the biome's own. */
    private BlockState rubble(double u) {
        BlockState slabBottom;
        BlockState loose;
        switch (palette) {
            case OBSIDIAN -> {
                slabBottom = b(ModGround.COBBLED_VOID_SLATE_SLAB.get());
                loose = u < 0.75 ? b(Blocks.OBSIDIAN) : b(ModGround.POLISHED_VOID_SLATE.get());
            }
            case PURPUR -> {
                slabBottom = b(Blocks.PURPUR_SLAB);
                loose = u < 0.75 ? b(Blocks.PURPUR_BLOCK) : b(ModShelf.SMALL_SHELF_CRYSTAL_BUD.get()).setValue(AmethystClusterBlock.FACING, Direction.UP);
            }
            case FIRST -> {
                slabBottom = b(Blocks.END_STONE_BRICK_SLAB);
                loose = u < 0.75 ? b(ModEndStone.CRACKED_END_STONE_BRICKS.get()) : b(ModEndStone.CHISELED_END_STONE_BRICKS.get());
            }
            case CHORUS -> {
                slabBottom = b(ModEndStone.MOSSY_END_COBBLESTONE_SLAB.get());
                loose = u < 0.75 ? b(ModEndStone.MOSSY_END_COBBLESTONE.get()) : b(Blocks.CHORUS_FLOWER).setValue(net.minecraft.world.level.block.ChorusFlowerBlock.AGE, 5);
            }
            default -> {
                slabBottom = b(ModGround.VOID_SLATE_BRICK_SLAB.get());
                loose = u < 0.75 ? b(ModGround.COBBLED_VOID_SLATE.get()) : b(ModEndStone.END_COBBLESTONE.get());
            }
        }
        return u < 0.8 ? slabBottom : loose;
    }

    /** Smooth value noise in [0, 1) over piece-local (x, z), features about {@code scale} blocks across: wear and fades in patches, not speckles. */
    double patches(int x, int z, double scale, int salt) {
        double fx = x / scale, fz = z / scale;
        int ix = (int) Math.floor(fx), iz = (int) Math.floor(fz);
        double u = fx - ix, v = fz - iz;
        u = u * u * (3 - 2 * u);
        v = v * v * (3 - 2 * v);
        double a = rand(salt + ix * 92821 + iz * 68917), b = rand(salt + (ix + 1) * 92821 + iz * 68917);
        double c = rand(salt + ix * 92821 + (iz + 1) * 68917), d = rand(salt + (ix + 1) * 92821 + (iz + 1) * 68917);
        return (a * (1 - u) + b * u) * (1 - v) + (c * (1 - u) + d * u) * v;
    }

    /** The piece's seeded number for a column. */
    double rand2(int x, int z, int salt) {
        return rand(salt * 1000003 + x * 7919 + z * 104729);
    }

    /** The outline's wobble at bearing {@code t}, in [-1, 1]: the arena is no stamped circle. */
    private double wobble(double t) {
        double p1 = rand(11) * Math.PI * 2, p2 = rand(12) * Math.PI * 2, p3 = rand(13) * Math.PI * 2;
        return 0.55 * Math.sin(3 * t + p1) + 0.3 * Math.sin(5 * t + p2) + 0.15 * Math.sin(11 * t + p3);
    }

    /** Where the vault stands (piece-local x, z): across the core from the gate. */
    public static int[] vaultSpot(int gateX, int gateZ) {
        double len = Math.max(1, Math.hypot(gateX, gateZ));
        return new int[] {(int) Math.round(-gateX / len * 4), (int) Math.round(-gateZ / len * 4)};
    }

    /** World gen tells no neighbours: gives the hive's, the geode's and the Upturned's crystal in this chunk its part in the columns it stands in. */
    private void fitCrystal(WorldGenLevel level, BoundingBox box) {
        BoundingBox mine = getBoundingBox();
        List<BlockPos> crystal = new ArrayList<>(), pearl = new ArrayList<>();
        for (BlockPos q : BlockPos.betweenClosed(Math.max(mine.minX(), box.minX()), Math.max(mine.minY(), box.minY()), Math.max(mine.minZ(), box.minZ()),
                Math.min(mine.maxX(), box.maxX()), Math.min(mine.maxY(), box.maxY()), Math.min(mine.maxZ(), box.maxZ())))
        {
            BlockState s = level.getBlockState(q);
            if (s.is(ModShelf.SHELF_CRYSTAL.get())) crystal.add(q.immutable());
            else if (s.is(ModGravity.UPFALL_CRYSTAL.get())) pearl.add(q.immutable());
        }
        CrystalShelfFeature.fit(level, crystal);
        io.github.rowena151.endoverhaul.gravity.UpfallCrystalBlock.fit(level, pearl);
    }

    @Override
    protected void build(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        ArenaDressing look = new ArenaDressing(this, style, alive, gateX, gateZ);
        BlockState[] s = look.stones() == null ? stones() : look.stones(), w = look.worn() == null ? worn() : look.worn();
        BlockState floor = s[0], accent = s[1], pillar = s[2], air = b(Blocks.AIR), stone = b(Blocks.END_STONE), cobble = b(ModEndStone.END_COBBLESTONE.get());
        int r = radius, headroom = DungeonConfig.arenaDressing() ? DungeonConfig.arenaDressingHeight() : 9, reach = reach(r), skirt = DungeonConfig.arenaSkirt(), step = DungeonConfig.arenaTerraceStep();
        double wob = DungeonConfig.arenaEdgeWobble(), wear = DungeonConfig.arenaWear(), rubbleChance = DungeonConfig.arenaRubble();
        double gateBearing = Math.atan2(gateZ, gateX), gateDist = Math.hypot(gateX, gateZ);
        for (int x = -reach; x <= reach; x++)
            for (int z = -reach; z <= reach; z++) {
                if (!inClip(x, 0, z)) continue;
                double d = Math.hypot(x, z), t = Math.atan2(z, x);
                int salt = x * 7919 + z * 104729;
                // The floor's ragged outline; kept whole round the gate's plate and over the creatures' spawn ring.
                double edge = r * (1 + wob * wobble(t)) + (rand(salt) - 0.5) * 0.8;
                edge = Math.max(edge, Math.max(DungeonConfig.spawnRadiusMax() + 1.5, look.leastEdge()));
                double off = Math.abs(Math.atan2(Math.sin(t - gateBearing), Math.cos(t - gateBearing)));
                if (off < 0.6) edge = Math.max(edge, gateDist + 2.5);
                int g = ground.at(x, z);
                int gy = g == Ground.NONE ? Ground.NONE : g - origin.getY();
                if (d <= edge) {
                    // The arena floor over the island's knot (tapering; founded to the ground below where there is ground).
                    int depth = (int) Math.round((1 - d / (edge + 1)) * 12) + 2 + (int) (rand(x * 31 + z) * 2);
                    for (int y = -1; y >= -depth; y--) set(x, y, z, y < -3 && rand(500 + x * 37 + z * 3 + y) < 0.25 ? cobble : stone);
                    if (!floating) foundation(x, -depth - 1, z, stone, 16);
                    boolean rim = d > edge - 1.5;
                    boolean ring = Math.abs(d - 7) < 0.5 || Math.abs(d - 3) < 0.5;
                    BlockState laid = look.floorAt(x, z, d, t);
                    BlockState top = laid != null && !rim ? laid : rim || ring ? accent : floor;
                    // Worn in patches, more toward the rim, never round the dais: cracked or cobbled, the island's own stone
                    // showing through only near the rim.
                    double wearHere = wear * (0.25 + 0.75 * (d / edge) * (d / edge));
                    if (d > 3.5 && patches(x, z, 3.5, 900) < wearHere * 1.4) {
                        double kind = patches(x, z, 5.0, 901);
                        top = kind < 0.45 ? w[0] : kind < 0.8 || d < edge * 0.75 ? w[1] : w[2];
                    } else if (rim && rand(902 + salt) < 0.3) top = w[0];
                    // the floor lies as its look has it, its risers and pit walls in the look's own stone
                    int lie = look.lie(x, z);
                    if (lie != 0) {
                        for (int y = Math.min(lie, 0) - 1; y < lie; y++) set(x, y, z, floor);
                        BlockState own = look.lieAt(x, z, lie);
                        if (own != null) top = own;
                    } else if (d < 11) for (int y = -3; y < 0; y++) set(x, y, z, floor);
                    set(x, lie, z, top);
                    for (int y = lie + 1; y <= headroom; y++) set(x, y, z, air);
                    continue;
                }
                // The rim: terraces stepping from the floor down (or up) to the island's own ground, so the arena sits in its
                // island instead of on it; over the void a crumbling lip.
                double width = Math.max(1, skirt * (1 + 0.35 * wobble(t + 1.3)));
                double tt = (d - edge) / width;
                if (skirt <= 0 || tt > 1) continue;
                double jag = rand(1200 + salt);
                int top;
                if (gy == Ground.NONE || gy < -24) {
                    if (tt > 0.45 && jag < tt * 0.8) continue; // the lip breaks off
                    top = -(int) Math.round(tt * 2.2);
                    int under = 1 + (int) Math.round((1 - tt) * 4 + rand(1201 + salt) * 2);
                    for (int y = top - 1; y >= top - under; y--) set(x, y, z, rand(1202 + salt + y) < 0.35 ? cobble : stone);
                } else {
                    double sm = tt * tt * (3 - 2 * tt);
                    double raw = gy * sm + (jag - 0.5) * step * 0.8;
                    top = (int) (step * Math.round(raw / step));
                    top = gy < 0 ? Math.max(gy, Math.min(0, top)) : Math.min(gy, Math.max(0, top));
                    if (top > gy) {
                        for (int y = top - 1; y > gy; y--) set(x, y, z, rand(1203 + salt + y) < 0.3 ? cobble : stone);
                    } else if (top < gy) {
                        for (int y = Math.min(gy, 24); y > top; y--) set(x, y, z, air);
                    }
                }
                // Its surface: the arena's worn stone near the floor, fading to the island's own ground.
                double blend = tt + (patches(x, z, 3.0, 1204) - 0.5) * 0.6;
                BlockState face = blend < 0.3 ? w[0] : blend < 0.55 ? w[1] : blend < 0.7 ? cobble : stone;
                set(x, top, z, face);
                if (rand(1500 + salt) < rubbleChance * (1 - tt * 0.5)) set(x, top + 1, z, rubble(rand(1501 + salt)));
            }
        // The entry arch: the way in from the gate home, framed.
        double ux = gateDist < 1 ? 0 : gateX / gateDist, uz = gateDist < 1 ? -1 : gateZ / gateDist;
        double ax = gateX - ux * 2.5, az = gateZ - uz * 2.5;
        int[][] arch = new int[2][];
        for (int side = 0; side < 2; side++) {
            double sgn = side == 0 ? -1 : 1;
            int px = (int) Math.round(ax - uz * 2.5 * sgn), pz = (int) Math.round(az + ux * 2.5 * sgn);
            arch[side] = new int[] {px, pz};
            for (int y = Math.min(1, look.lie(px, pz) + 1); y <= 4; y++) set(px, y, pz, pillar);
        }
        int lx0 = arch[0][0], lz0 = arch[0][1], lx1 = arch[1][0], lz1 = arch[1][1];
        int n = Math.max(1, Math.max(Math.abs(lx1 - lx0), Math.abs(lz1 - lz0)));
        for (int i = 0; i <= n; i++)
            set((int) Math.round(lx0 + (lx1 - lx0) * i / (double) n), 5, (int) Math.round(lz0 + (lz1 - lz0) * i / (double) n), accent);
        set((int) Math.round(ax), 4, (int) Math.round(az), Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.DOWN));
        // The ring of pillars round the rim, an end rod on each (the arena's lights); some broken, their tops fallen inward.
        for (int i = 0; i < 8 && look.pillars(); i++) {
            double a = i * Math.PI / 4 + Math.PI / 8 + (rand(710 + i) - 0.5) * 0.25;
            double pr = r - 2.5;
            int px = (int) Math.round(Math.cos(a) * pr), pz = (int) Math.round(Math.sin(a) * pr);
            if (Math.abs(px - gateX) <= 2 && Math.abs(pz - gateZ) <= 2) continue; // leave the way to the gate open
            boolean nearArch = false;
            for (int[] q : arch) nearArch |= Math.abs(px - q[0]) <= 2 && Math.abs(pz - q[1]) <= 2;
            if (nearArch) continue;
            boolean broken = rand(700 + i) < DungeonConfig.arenaBrokenPillars();
            int foot = look.lie(px, pz);
            if (!broken) {
                int h = 3 + (rand(730 + i) < 0.3 ? 1 : 0);
                for (int y = 1; y <= h; y++) set(px, foot + y, pz, pillar);
                set(px, foot + h + 1, pz, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP));
                continue;
            }
            int h = 1 + (int) (rand(720 + i) * 2);
            for (int y = 1; y <= h; y++) set(px, foot + y, pz, pillar);
            set(px, foot + h + 1, pz, rubble(rand(740 + i) * 0.5));
            // The fallen top lies on the floor inward of its stump, its rod still lit at the end.
            double fx = -Math.cos(a), fz = -Math.sin(a);
            BlockState lying = pillar.hasProperty(net.minecraft.world.level.block.RotatedPillarBlock.AXIS)
                    ? pillar.setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Math.abs(fx) > Math.abs(fz) ? Direction.Axis.X : Direction.Axis.Z)
                    : pillar;
            for (int k = 2; k <= 3; k++) {
                int qx = px + (int) Math.round(fx * k), qz = pz + (int) Math.round(fz * k);
                set(qx, look.lie(qx, qz) + 1, qz, lying);
            }
            Direction out = Math.abs(fx) > Math.abs(fz) ? (fx > 0 ? Direction.EAST : Direction.WEST) : (fz > 0 ? Direction.SOUTH : Direction.NORTH);
            int ex = px + (int) Math.round(fx * 4), ez = pz + (int) Math.round(fz * 4);
            set(ex, look.lie(ex, ez) + 1, ez, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, out));
        }
        look.build();
        if (style == ArenaStyle.HIVE_SPIRE || style == ArenaStyle.UPTURNED) fitCrystal(level, box);
        // The dais and the Trial Core, told the ground its runs' themes come from.
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++) set(x, 0, z, accent);
        set(0, 1, 0, ModDungeons.TRIAL_CORE.get().defaultBlockState());
        if (inClip(0, 1, 0) && level.getBlockEntity(at(0, 1, 0)) instanceof io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity core) {
            core.setGround(style.ground());
            if (pair == null) core.setWild();
        }
        // The vault across the floor from the gate, facing the core.
        int[] v = vaultSpot(gateX, gateZ);
        Direction face = Math.abs(v[0]) >= Math.abs(v[1]) ? (v[0] > 0 ? Direction.WEST : Direction.EAST) : (v[1] > 0 ? Direction.NORTH : Direction.SOUTH);
        set(v[0], 0, v[1], accent);
        set(v[0], 1, v[1], ModDungeons.TRIAL_VAULT.get().defaultBlockState().setValue(TrialVaultBlock.FACING, face));
        // The gate home on its plate at the near rim, a shelf bud under it as at every waystone.
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++) set(gateX + x, 0, gateZ + z, b(ModGround.POLISHED_VOID_SLATE.get()));
        if (pair != null) {
            set(gateX, 1, gateZ, ModShelf.SMALL_SHELF_CRYSTAL_BUD.get().defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP));
            RiftWaystonePiece.gate(this, gateX, RiftWaystonePiece.GATE_DY, gateZ, pair, 1, ref);
        }
        for (int[] c : new int[][] {{-1, -1}, {1, 1}})
                set(gateX + c[0], 1, gateZ + c[1], ModTearPond.TEAL_FROGLIGHT.get().defaultBlockState());
    }
}
