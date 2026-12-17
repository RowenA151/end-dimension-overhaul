package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.lattice.CellPos;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * The perch (an end-stone dais with a bedrock post the dragon lands on; no exit portal: the way home is the Eyrie's own
 * arrival portal, see {@link EyriePortal}) and the ring of obsidian pillars, each topped
 * with bedrock and an End Crystal; the two shortest are caged. Origin is the perch floor.
 */
public class EyrieArenaPiece extends BuildPiece {
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private final CellPos cell;
    /** Each pillar's base, relative to the perch floor (computed from the noise surface at placement). */
    private final int[] bases;
    /** How far the perch floor stands above the ground it was raised from: the hill's height. */
    private final int rise;

    public EyrieArenaPiece(BlockPos origin, long seed, CellPos cell, int[] bases, int rise) {
        super(ModDragon.EYRIE_ARENA_PIECE.get(), origin, seed, box(origin, bases.length, rise));
        this.cell = cell;
        this.bases = bases;
        this.rise = rise;
    }

    public EyrieArenaPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModDragon.EYRIE_ARENA_PIECE.get(), tag);
        this.cell = CellPos.fromKey(tag.getLong("cell"));
        this.bases = tag.getIntArray("bases");
        this.rise = tag.getInt("rise");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putLong("cell", cell.key());
        tag.putIntArray("bases", bases);
        tag.putInt("rise", rise);
    }

    private static BoundingBox box(BlockPos o, int count, int rise) {
        int maxRadius = 2 + 3 * Math.max(0, count - 1) / 9; // DragonArena: the tallest pillar is the thickest
        int r = Math.max(EndOverhaulConfig.pillarRing() + Math.max(6, maxRadius + 3), HILL_TOP + rise + 5), top = 22 + 3 * Math.max(0, count - 1) + 5;
        return new BoundingBox(o.getX() - r, o.getY() - 31 - rise, o.getZ() - r, o.getX() + r, o.getY() + top, o.getZ() + r);
    }

    private List<DragonArena.Pillar> pillars() {
        return DragonArena.pillars(seed, cell, bases.length, EndOverhaulConfig.pillarRing(), io.github.rowena151.endoverhaul.config.EndOverhaulConfig.pillarGapDegrees());
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        begin(level, box);
        hill();
        dais();
        scorchRings();
        // T13: the nest. The vault room under the dais is gone (the Eyrie Vault is in the Spire's vault pod).
        nestGround();
        roostStair();
        cradles();
        shards();
        scalePiles();

        List<DragonArena.Pillar> pillars = pillars();
        for (int i = 0; i < pillars.size(); i++) {
            DragonArena.Pillar p = pillars.get(i);
            pillar(p, bases[i], i);
            set(p.dx(), p.height(), p.dz(), Blocks.BEDROCK.defaultBlockState());
            set(p.dx(), p.height() + 1, p.dz(), Blocks.FIRE.defaultBlockState());
            if (p.caged()) cage(p);
            if (inClip(p.dx(), p.height() + 1, p.dz())) {
                EndCrystal crystal = EntityType.END_CRYSTAL.create(level.getLevel());
                if (crystal != null) {
                    BlockPos at = at(p.dx(), p.height() + 1, p.dz());
                    crystal.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
                    crystal.setShowBottom(true);
                    level.addFreshEntity(crystal);
                }
            }
        }
    }

    /**
     * One crystal pillar: an obsidian shaft veined with crying obsidian, rooted in the ground by four fins on a plinth of
     * void slate, and a corbelled collar of void slate under its bedrock top. The top (bedrock at the pillar's height, the
     * crystal on it) stays where the fight and the resummon look for it.
     */
    private void pillar(DragonArena.Pillar p, int base, int index) {
        int r = p.radius(), h = p.height();
        BlockState obsidian = Blocks.OBSIDIAN.defaultBlockState(), crying = Blocks.CRYING_OBSIDIAN.defaultBlockState();
        // Where the ground is at the pillar's foot: the base is sunk four blocks into it (EyrieArenaStructure).
        boolean grounded = base > -30 - rise;
        int foot = base + 4;
        int vein = (int) (rand(7100 + index) * 4);
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++) {
                if (x * x + z * z > r * r + 1) continue;
                if (!inClip(p.dx() + x, 0, p.dz() + z)) continue;
                boolean rim = x * x + z * z > (r - 1) * (r - 1) + 1;
                // a vein runs up one face: crying obsidian in broken runs
                boolean onVein = rim && (vein == 0 ? x == r : vein == 1 ? x == -r : vein == 2 ? z == r : z == -r);
                for (int y = base; y < h; y++) {
                    boolean cry = onVein ? Math.floorMod(y * 7 + index, 11) < 4 : rim && rand(7200 + index * 977 + x * 131 + z * 17 + y * 3) < .04;
                    set(p.dx() + x, y, p.dz() + z, cry ? crying : obsidian);
                }
            }
        BlockState slateBricks = io.github.rowena151.endoverhaul.registry.ModGround.VOID_SLATE_BRICKS.get().defaultBlockState();
        BlockState polished = io.github.rowena151.endoverhaul.registry.ModGround.POLISHED_VOID_SLATE.get().defaultBlockState();
        // The collar: void slate brick corbels under a polished ring two blocks below the top.
        for (int x = -r - 1; x <= r + 1; x++)
            for (int z = -r - 1; z <= r + 1; z++) {
                int d2 = x * x + z * z;
                if (d2 <= r * r + 1 || d2 > (r + 1) * (r + 1) + 1) continue;
                set(p.dx() + x, h - 2, p.dz() + z, polished);
                set(p.dx() + x, h - 3, p.dz() + z, io.github.rowena151.endoverhaul.registry.ModGround.VOID_SLATE_BRICK_STAIRS.get().defaultBlockState()
                        .setValue(net.minecraft.world.level.block.StairBlock.FACING, inwardOf(x, z)).setValue(net.minecraft.world.level.block.StairBlock.HALF,
                                net.minecraft.world.level.block.state.properties.Half.TOP));
            }
        if (!grounded) return;
        // The roots: four fins stepping out from the shaft, on a plinth of void slate round the foot.
        int finTop = foot + Math.max(3, (h - foot) / 5);
        for (Direction d : Direction.Plane.HORIZONTAL)
            for (int k = 1; k <= 2; k++) {
                int x = p.dx() + d.getStepX() * (r + k), z = p.dz() + d.getStepZ() * (r + k);
                if (!inClip(x, 0, z)) continue;
                BlockPos g = surface(x, foot + 3, z);
                // no fin over a drop: only where the ground is near the pillar's foot
                if (g == null || g.getY() - origin.getY() < foot - 5) continue;
                int top = k == 1 ? finTop : foot + 2;
                int from = Math.min(foot, g.getY() - origin.getY() + 1);
                fill(x, from, z, x, top, z, obsidian);
                set(x, top + 1, z, io.github.rowena151.endoverhaul.registry.ModGround.POLISHED_VOID_SLATE_STAIRS.get().defaultBlockState()
                        .setValue(net.minecraft.world.level.block.StairBlock.FACING, d.getOpposite()));
            }
        for (int x = -r - 2; x <= r + 2; x++)
            for (int z = -r - 2; z <= r + 2; z++) {
                int d2 = x * x + z * z;
                if (d2 <= r * r + 1 || d2 > (r + 2) * (r + 2) + 1 || !inClip(p.dx() + x, 0, p.dz() + z)) continue;
                BlockPos g = surface(p.dx() + x, foot + 3, p.dz() + z);
                if (g == null) continue;
                int y = g.getY() - origin.getY();
                if (y < foot - 4 || y > foot + 2) continue;
                if (!level().getBlockState(g.above()).isAir()) continue;
                boolean outer = d2 > (r + 1) * (r + 1) + 1;
                set(p.dx() + x, y + 1, p.dz() + z, outer
                        ? io.github.rowena151.endoverhaul.registry.ModGround.VOID_SLATE_BRICK_STAIRS.get().defaultBlockState()
                                .setValue(net.minecraft.world.level.block.StairBlock.FACING, inwardOf(x, z))
                        : rand(7300 + x * 31 + z) < .3 ? polished : slateBricks);
            }
    }

    /**
     * Rings of Scorched End Stone round the perch, where the dragon's fire has fallen for ages: the open End Stone
     * ground within {@code ground.scorchedRadius} of the perch, in rings ({@link io.github.rowena151.endoverhaul.ground.GroundMath#scorched}).
     * Only End Stone under open air turns, so the dais and anything built stay as they are.
     */
    /** How far above the dais and how far down the scorched-ring scan looks for ground. */
    private static final int SCORCH_SCAN_UP = 4, SCORCH_SCAN_DOWN = 64;

    private void scorchRings() {
        int radius = Math.min(EndOverhaulConfig.scorchedRadius(), EndOverhaulConfig.pillarRing() + 6);
        BlockState scorched = io.github.rowena151.endoverhaul.registry.ModGround.SCORCHED_END_STONE.get().defaultBlockState();
        for (int x = -radius; x <= radius; x++)
            for (int z = -radius; z <= radius; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= 6 || !io.github.rowena151.endoverhaul.ground.GroundMath.scorched(d, radius, EndOverhaulConfig.scorchedRingPeriod(),
                        EndOverhaulConfig.scorchedRingShare(), io.github.rowena151.endoverhaul.ground.GroundMath.unit(seed, x, 3, z))) continue;
                if (!inClip(x, 0, z)) continue;
                // Scan down for the ground: the _WG heightmaps do not see the hill this piece has just raised.
                BlockPos.MutableBlockPos p = at(x, SCORCH_SCAN_UP, z).mutable();
                for (int k = 0; k < SCORCH_SCAN_DOWN && level().getBlockState(p).isAir(); k++) p.move(0, -1, 0);
                if (level().getBlockState(p).is(Blocks.END_STONE) && level().getBlockState(p.above()).isAir()) level().setBlock(p, scorched, 2);
            }
    }

    /**
     * The perch: a dais of end stone bricks ringed in purpur with a bevelled rim, inlaid with spokes of polished void
     * slate and crying obsidian studs, an obsidian collar and the bedrock post. No exit
     * portal bowl (Rowen, 2026-12-16: "the nest is not a portal"): the dais is solid round the post.
     */
    private void dais() {
        BlockState polished = io.github.rowena151.endoverhaul.registry.ModGround.POLISHED_VOID_SLATE.get().defaultBlockState();
        for (int x = -7; x <= 7; x++)
            for (int z = -7; z <= 7; z++) {
                int d2 = x * x + z * z;
                if (d2 > 53) continue;
                if (d2 > 36) { // the bevelled rim: purpur stairs stepping down outward
                    if (lane(x, z)) continue;
                    set(x, 0, z, Blocks.PURPUR_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, inwardOf(x, z)));
                    continue;
                }
                fill(x, -3, z, x, -1, z, Blocks.END_STONE.defaultBlockState());
                boolean spoke = (x == 0 || z == 0 || Math.abs(x) == Math.abs(z)) && d2 > 4 && d2 <= 20;
                BlockState m = d2 > 25 ? (Math.floorMod(x + z, 2) == 0 ? Blocks.PURPUR_BLOCK.defaultBlockState() : Blocks.PURPUR_PILLAR.defaultBlockState())
                        : d2 == 0 ? Blocks.OBSIDIAN.defaultBlockState() : d2 <= 2 ? polished
                        : spoke ? (d2 == 16 || d2 == 18 ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : polished)
                        : Blocks.END_STONE_BRICKS.defaultBlockState();
                set(x, 0, z, m);
                fill(x, 1, z, x, 8, z, AIR);
            }
        fill(0, 1, 0, 0, 3, 0, Blocks.BEDROCK.defaultBlockState());
    }

    /** The horizontal side facing the perch from (x, z). */
    private static Direction inwardOf(int x, int z) {
        return Math.abs(x) >= Math.abs(z) ? (x > 0 ? Direction.WEST : Direction.EAST) : (z > 0 ? Direction.NORTH : Direction.SOUTH);
    }

    /** The hill's flat top (the dais and a ledge round it), and how far out its foot reaches. */
    public static final int HILL_TOP = 9;

    /**
     * The hill the perch stands on: a rough cone of end stone from the dais down to the ground, stepping out about a
     * block for each block down, its edge broken by a per-column wobble. A column is only filled where there is ground
     * under it within the piece, so the hill never hangs over the void.
     */
    private void hill() {
        if (rise <= 0) return;
        // Never out to the arrival room at the Eyrie centre (perchOffset away), whatever the config.
        int foot = Math.min(HILL_TOP + rise + 2, EndOverhaulConfig.perchOffset() - 14);
        BlockState stone = Blocks.END_STONE.defaultBlockState();
        BlockState slate = io.github.rowena151.endoverhaul.registry.ModGround.VOID_SLATE.get().defaultBlockState();
        BlockState crustedStone = io.github.rowena151.endoverhaul.registry.ModGround.CRUSTED_END_STONE.get().defaultBlockState();
        for (int x = -foot; x <= foot; x++)
            for (int z = -foot; z <= foot; z++) {
                double d = Math.sqrt(x * x + z * z);
                int wobble = (int) (Math.floorMod(net.minecraft.util.Mth.getSeed(x, (int) cell.key(), z) ^ seed, 5L)) - 2;
                int top = terraceTop(d + (d > HILL_TOP + 2 ? wobble * 0.4 : 0));
                if (top < -rise - 1 || d > foot) continue;
                if (!inClip(x, top, z)) continue;
                int bottom = Integer.MIN_VALUE;
                for (int y = top - 1; y >= -31 - rise; y--) {
                    BlockState under = level().getBlockState(at(x, y, z));
                    if (!under.isAir() && under.getFluidState().isEmpty()) {
                        bottom = y + 1;
                        break;
                    }
                }
                if (bottom == Integer.MIN_VALUE || bottom > top) continue;
                // Strata: bands of Void Slate and Crusted End Stone through the End Stone, tilted and broken by the wobble.
                for (int y = bottom; y < top; y++) {
                    int band = Math.floorMod(y + (int) Math.round(x * 0.25 + z * 0.15) + wobble / 2, 7);
                    set(x, y, z, band == 0 ? slate : band == 3 && d > HILL_TOP + 1 ? crustedStone : stone);
                }
                // The Roost's terraces: treads of Scorched End Stone, risers of End Stone (T13).
                if (d > 6) set(x, top, z, d > HILL_TOP ? scorched() : stone);
            }
    }

    private void cage(DragonArena.Pillar p) {
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++)
                for (int y = 0; y <= 3; y++) {
                    boolean side = Math.abs(x) == 2 || Math.abs(z) == 2;
                    if (y == 3 || side) {
                        BlockState bars = Blocks.IRON_BARS.defaultBlockState()
                                .setValue(IronBarsBlock.NORTH, z != -2 || y == 3).setValue(IronBarsBlock.SOUTH, z != 2 || y == 3)
                                .setValue(IronBarsBlock.WEST, x != -2 || y == 3).setValue(IronBarsBlock.EAST, x != 2 || y == 3);
                        set(p.dx() + x, p.height() + y, p.dz() + z, bars);
                    }
                }
    }

    private static BlockState scorched() {
        return io.github.rowena151.endoverhaul.registry.ModGround.SCORCHED_END_STONE.get().defaultBlockState();
    }

    /** The hill's top at distance d from the perch: flat to HILL_TOP, then terraces stepping down {@code eyrie.terraceStep} at a time. */
    static int terraceTop(double d) {
        if (d <= HILL_TOP) return 0;
        int step = Math.max(1, EndOverhaulConfig.nestTerraceStep());
        double drop = (d - HILL_TOP) * 0.95;
        return -step * (int) Math.ceil(drop / step);
    }

    /** The surface block of column (x, z) at or below dy, scanning down through air; null if none within reach. */
    private BlockPos surface(int x, int dy, int z) {
        BlockPos.MutableBlockPos p = at(x, dy, z).mutable();
        for (int k = 0; k < SCORCH_SCAN_DOWN + rise && level().getBlockState(p).isAir(); k++) p.move(0, -1, 0);
        return level().getBlockState(p).isAir() ? null : p.immutable();
    }

    /** Whether relative column (x, z) is the stair's lane up the hill's north face, toward the Spire. */
    private static boolean lane(int x, int z) {
        return Math.abs(x) <= 1 && z < -6;
    }

    /**
     * The nest's ground (T13): within {@code eyrie.nestClearRadius} of the perch, open End Stone and Grove soil turns to
     * a patchwork of Scorched End Stone, Worn End Stone and Chorus Loam; the scorched rings stay. Trees, chorus and grove
     * flora are kept out by EyrieGen, so nothing grows over it.
     */
    private void nestGround() {
        int radius = EndOverhaulConfig.nestClearRadius();
        BlockState worn = io.github.rowena151.endoverhaul.registry.ModLith.WORN_END_STONE.get().defaultBlockState();
        BlockState loam = io.github.rowena151.endoverhaul.registry.ModGround.CHORUS_LOAM.get().defaultBlockState();
        for (int x = -radius; x <= radius; x++)
            for (int z = -radius; z <= radius; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= 6 || d > radius || !inClip(x, 0, z) || lane(x, z)) continue;
                BlockPos p = surface(x, SCORCH_SCAN_UP, z);
                if (p == null || !level().getBlockState(p.above()).isAir()) continue;
                BlockState s = level().getBlockState(p);
                if (!s.is(Blocks.END_STONE) && !s.is(io.github.rowena151.endoverhaul.registry.ModGround.END_GROUND)) continue;
                double n = io.github.rowena151.endoverhaul.ground.GroundMath.noise(seed, x + origin.getX(), z + origin.getZ(), 5);
                double edge = d / Math.max(1, radius);
                level().setBlock(p, n < 0.45 - edge * 0.2 ? scorched() : n < 0.72 ? worn : loam, 2);
            }
    }

    /** Whether a scale pile may lie on this block: the hill's own ground, never the stair, the dais or a pillar. */
    private static boolean pileGround(BlockState s) {
        return s.is(Blocks.END_STONE) || s.is(io.github.rowena151.endoverhaul.registry.ModGround.END_GROUND) || s.is(scorched().getBlock())
                || s.is(io.github.rowena151.endoverhaul.registry.ModLith.WORN_END_STONE.get()) || s.is(io.github.rowena151.endoverhaul.registry.ModGround.VOID_SLATE.get());
    }

    /** A stair of Scorched End Stone Bricks up the hill's north face, from the Spire's side to the dais. */
    private void roostStair() {
        if (rise <= 0) return;
        BlockState bricks = io.github.rowena151.endoverhaul.registry.ModGround.SCORCHED_END_STONE_BRICKS.get().defaultBlockState();
        BlockState wall = io.github.rowena151.endoverhaul.registry.ModGround.SCORCHED_END_STONE_BRICK_WALL.get().defaultBlockState();
        BlockState stair = io.github.rowena151.endoverhaul.registry.ModGround.SCORCHED_END_STONE_BRICK_STAIRS.get().defaultBlockState()
                .setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.SOUTH);
        int foot = Math.min(HILL_TOP + rise + 2, EndOverhaulConfig.perchOffset() - 14);
        for (int z = -7; z >= -foot; z--) {
            int y = Math.min(0, (int) Math.round(-(-z - HILL_TOP) * 0.95));
            if (-z <= HILL_TOP) y = 0;
            int below = Math.min(0, (int) Math.round(-(-z - 1 - HILL_TOP) * 0.95));
            if (-z - 1 <= HILL_TOP) below = 0;
            for (int x = -1; x <= 1; x++) {
                if (!inClip(x, y, z)) continue;
                BlockPos g = surface(x, y - 1, z);
                if (g == null) continue;
                int from = g.getY() - origin.getY();
                if (from < y - 1) fill(x, from + 1, z, x, y - 1, z, bricks);
                set(x, y, z, below > y ? stair : bricks);
                fill(x, y + 1, z, x, y + 4, z, AIR);
            }
            // The cheek walls: brick down to the hill, a balustrade along the top, lamp posts every fourth step.
            for (int cx = -2; cx <= 2; cx += 4) {
                if (!inClip(cx, y, z)) continue;
                BlockPos cg = surface(cx, y, z);
                if (cg == null) continue;
                int cfrom = Math.max(y - 12, cg.getY() - origin.getY() + 1);
                if (cfrom <= y) fill(cx, cfrom, z, cx, y, z, bricks);
                boolean post = Math.floorMod(z, 4) == 0;
                net.minecraft.world.level.block.state.properties.WallSide side = post ? net.minecraft.world.level.block.state.properties.WallSide.NONE
                        : net.minecraft.world.level.block.state.properties.WallSide.LOW;
                set(cx, y + 1, z, wall.setValue(net.minecraft.world.level.block.WallBlock.UP, post)
                        .setValue(net.minecraft.world.level.block.WallBlock.NORTH_WALL, side).setValue(net.minecraft.world.level.block.WallBlock.SOUTH_WALL, side));
                set(cx, y + 2, z, post ? Blocks.END_ROD.defaultBlockState() : AIR);
            }
        }
    }

    /** Angle (radians, 0 = +x toward +z) of the i-th of n nest pieces, kept off the stair's lane to the north. */
    private double angle(int i, int n, int salt) {
        double lane = -Math.PI / 2, a = lane + Math.toRadians(30) + (Math.PI * 2 - Math.toRadians(60)) * (i + rand(salt + i)) / Math.max(1, n);
        return a;
    }

    /**
     * Crystal cradle alcoves (T13): niches cut into the first terrace's riser, each holding an amethyst cluster on a
     * purpur cradle between two End Rods. No End Crystal: a crystal here would heal the dragon.
     */
    private void cradles() {
        int n = EndOverhaulConfig.nestCradleAlcoves();
        if (rise <= 0) return;
        int floor = terraceTop(HILL_TOP + 1.5);
        for (int i = 0; i < n; i++) {
            double a = angle(i, n, 4100), ux = Math.cos(a), uz = Math.sin(a), vx = -uz, vz = ux;
            for (int depth = -1; depth <= 2; depth++)
                for (int w = -1; w <= 1; w++) {
                    int x = (int) Math.round(ux * (HILL_TOP + 1 - depth) + vx * w), z = (int) Math.round(uz * (HILL_TOP + 1 - depth) + vz * w);
                    if (depth == 2) { // the back wall
                        fill(x, floor + 1, z, x, floor + 2, z, Blocks.CRYING_OBSIDIAN.defaultBlockState());
                        continue;
                    }
                    set(x, floor, z, Blocks.OBSIDIAN.defaultBlockState());
                    fill(x, floor + 1, z, x, floor + 2, z, AIR);
                    set(x, floor + 3, z, Blocks.PURPUR_BLOCK.defaultBlockState());
                }
            int cx = (int) Math.round(ux * HILL_TOP), cz = (int) Math.round(uz * HILL_TOP);
            set(cx, floor + 1, cz, Blocks.PURPUR_SLAB.defaultBlockState());
            set(cx, floor + 2, cz, Blocks.AMETHYST_CLUSTER.defaultBlockState());
            for (int w : new int[] {-1, 1}) {
                int x = (int) Math.round(ux * HILL_TOP + vx * w), z = (int) Math.round(uz * HILL_TOP + vz * w);
                set(x, floor + 1, z, Blocks.END_ROD.defaultBlockState());
            }
        }
    }

    /** Fallen pillar shards (T13): short lengths of obsidian pillar lying on the ground round the hill, banded with crying obsidian. */
    private void shards() {
        int n = EndOverhaulConfig.nestPillarShards();
        for (int i = 0; i < n; i++) {
            double a = angle(i, n, 5200);
            double r = HILL_TOP + rise + 2 + rand(5300 + i) * 6;
            double dir = rand(5400 + i) * Math.PI * 2;
            int len = 4 + (int) (rand(5500 + i) * 4);
            for (int k = 0; k < len; k++) {
                int x = (int) Math.round(Math.cos(a) * r + Math.cos(dir) * k), z = (int) Math.round(Math.sin(a) * r + Math.sin(dir) * k);
                if (!inClip(x, 0, z) || lane(x, z)) continue;
                BlockPos g = surface(x, SCORCH_SCAN_UP, z);
                if (g == null) continue;
                int y = g.getY() - origin.getY();
                BlockState block = k == len / 2 ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : Blocks.OBSIDIAN.defaultBlockState();
                set(x, y, z, block); // half sunk
                set(x, y + 1, z, block);
                int px = (int) Math.round(-Math.sin(dir)), pz = (int) Math.round(Math.cos(dir));
                set(x + px, y + 1, z + pz, block);
                set(x - px, y + 1, z - pz, block);
                if (k % 3 != 1) set(x, y + 2, z, block);
            }
        }
    }

    /** Shed-scale piles on Worn End Stone (T13): where the dragon rests and sheds. */
    private void scalePiles() {
        int n = EndOverhaulConfig.nestScalePiles();
        BlockState worn = io.github.rowena151.endoverhaul.registry.ModLith.WORN_END_STONE.get().defaultBlockState();
        for (int i = 0; i < n; i++) {
            double a = angle(i, n, 6100), r = 7.5 + rand(6200 + i) * (HILL_TOP + 8);
            int cx = (int) Math.round(Math.cos(a) * r), cz = (int) Math.round(Math.sin(a) * r);
            for (int x = cx - 2; x <= cx + 2; x++)
                for (int z = cz - 2; z <= cz + 2; z++) {
                    int dx = x - cx, dz = z - cz;
                    if (dx * dx + dz * dz > 4 + rand(6300 + i * 31 + dx * 7 + dz) * 2 || !inClip(x, 0, z) || lane(x, z)) continue;
                    BlockPos g = surface(x, SCORCH_SCAN_UP, z);
                    if (g == null || !level().getBlockState(g.above()).isAir() || !pileGround(level().getBlockState(g))) continue;
                    int y = g.getY() - origin.getY();
                    set(x, y, z, worn);
                    int layers = dx * dx + dz * dz <= 1 ? 2 + (int) (rand(6400 + i) * 2) : 1;
                    set(x, y + 1, z, io.github.rowena151.endoverhaul.registry.ModDragon.SCALE_PILE.get().defaultBlockState()
                            .setValue(io.github.rowena151.endoverhaul.dragon.ScalePileBlock.LAYERS, layers));
                }
        }
    }
}
