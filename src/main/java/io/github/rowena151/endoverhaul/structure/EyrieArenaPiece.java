package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.BurnPattern;
import io.github.rowena151.endoverhaul.dragon.NestMassif;
import io.github.rowena151.endoverhaul.dragon.ScalePileBlock;
import io.github.rowena151.endoverhaul.ground.GroundMath;
import io.github.rowena151.endoverhaul.lattice.CellPos;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModLith;
import io.github.rowena151.endoverhaul.worldgen.EyrieGen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * The dragon's nest (Rowen, 2026-12-17: "this bedrock pillar needs to go and this nest made a bit nicer with the middle
 * recessed"; "dragon's nest needs to look more natural"): a rough hill of End Stone and Void Slate raised over the
 * ground, its top a hollow the dragon lies in, ringed by a broken lip of rock with jagged spurs leaning out of it. The
 * hollow's floor is scorched and crusted and littered with shed scales, great ribs curl in over it and its hoard lies
 * heaped at the back; one block of bedrock lies flush at its bottom,
 * the socket the dragon lands on and a Heart is set on to resummon it. A low breach in the north lip, where the dragon's
 * tail drags, runs down a scree spur toward the Spire: the way up. Bones and fallen pillar shards lie round the flanks,
 * and the dragon's fire has scorched the ground about the hill in ragged bands. No exit portal: the way home is the
 * Eyrie's own arrival portal ({@link EyriePortal}). The crystal pillars are {@link EyriePillarPiece}s of their own.
 *
 * <p>Every shape is noise over the world position and this piece's seed: no two nests alike, no circles or spokes.
 * The origin is the hill's top level (the lip's foot); the socket is {@link #HOLLOW} blocks below it.
 */
public class EyrieArenaPiece extends BuildPiece {
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    /** The hill's top: the hollow and its lip lie within this many blocks (give or take the shape's lobes). */
    public static final int HILL_TOP = 9;
    /** How far the hollow's floor (the socket's top) lies below the hill's top level. */
    public static final int HOLLOW = 3;
    /** In shape units: the flat of the hollow's floor, the hollow's edge, and the lip's outer foot. */
    private static final double FLOOR = 2.4, BOWL = 6.4, LIP = 10.0;
    /** Half the width of the First's stair up to the nest, without its kerbs. */
    private static final double STAIR = 2.5;
    /** How far above the dais and how far down the ground scans look (the scans start higher over a tall sub-peak). */
    private static final int SCAN_UP = 12, SCAN_DOWN = 64;

    private final CellPos cell;
    /** How far the hill's top stands above the ground it was raised from. */
    private final int rise;
    /** The outline's lobes: phases and strengths of three harmonics round the hollow, and the lip's own wander. */
    private final double p2, p3, p5, a2, a3, lipPhase;
    /** The flanks' massif: long axis, cliff side, sub-peak, shoulders, buttresses and gullies (see {@link NestMassif}). */
    private final NestMassif.Layout massif;
    /** How far above the hill's top level the scans start and the hollow is cleared: over the massif's highest top. */
    private final int scanUp;

    public EyrieArenaPiece(BlockPos origin, long seed, CellPos cell, int rise) {
        super(ModDragon.EYRIE_ARENA_PIECE.get(), origin, seed, box(origin, rise));
        this.cell = cell;
        this.rise = rise;
        this.p2 = rand(11) * Math.PI * 2;
        this.p3 = rand(12) * Math.PI * 2;
        this.p5 = rand(13) * Math.PI * 2;
        this.a2 = 0.10 + rand(14) * 0.10;
        this.a3 = 0.05 + rand(15) * 0.07;
        this.lipPhase = rand(16) * Math.PI * 2;
        this.massif = NestMassif.layout(seed ^ origin.asLong() ^ 0x3A55_1FL, EndOverhaulConfig.nestMassif());
        this.scanUp = scanUp(massif.p());
    }

    public EyrieArenaPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModDragon.EYRIE_ARENA_PIECE.get(), tag);
        this.cell = CellPos.fromKey(tag.getLong("cell"));
        this.rise = tag.getInt("rise");
        this.p2 = rand(11) * Math.PI * 2;
        this.p3 = rand(12) * Math.PI * 2;
        this.p5 = rand(13) * Math.PI * 2;
        this.a2 = 0.10 + rand(14) * 0.10;
        this.a3 = 0.05 + rand(15) * 0.07;
        this.lipPhase = rand(16) * Math.PI * 2;
        this.massif = NestMassif.layout(seed ^ origin.asLong() ^ 0x3A55_1FL, EndOverhaulConfig.nestMassif());
        this.scanUp = scanUp(massif.p());
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putLong("cell", cell.key());
        tag.putInt("rise", rise);
    }

    /** How far out the hill's foot can reach (its lobes, shoulders and the scree spur included). */
    public static int foot(int rise) {
        return (int) Math.ceil((LIP + 2) * 1.32 + rise * 2.0) + 8; // the gentle skirt, and the shoulders' benches
    }

    /** Blocks round an Eyrie's perch whose ground this piece lays, burn and all; the breath zone's scour begins past it. */
    public static int roost() {
        return Math.max(foot(EndOverhaulConfig.perchRise()), EndOverhaulConfig.nestClearRadius());
    }

    private static BoundingBox box(BlockPos o, int rise) {
        int r = Math.max(foot(rise), EndOverhaulConfig.nestClearRadius()) + 4;
        int up = scanUp(EndOverhaulConfig.nestMassif()) + 4;
        return new BoundingBox(o.getX() - r, o.getY() - 31 - rise, o.getZ() - r, o.getX() + r, o.getY() + up, o.getZ() + r);
    }

    /**
     * How far above the hill's top level the scans start: over the massif's highest top plus the flank's roughness
     * (knolls and outcrops, under four blocks), so a tall sub-peak is never cut flat by the box nor buried under litter.
     */
    private static int scanUp(NestMassif.Params p) {
        return Math.max(SCAN_UP, (int) Math.ceil(NestMassif.maxHeight(p)) + 6);
    }

    @Override
    protected void build(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        hill();
        nestGround();
        hollowFloor();
        stair();
        ribs();
        spurs();
        tors();
        bones();
        shards();
        spoils();
        scalePiles();
        rubble();
        socket();
    }

    // ---- the shape ----

    /** The outline's stretch toward angle {@code a}: three harmonics, so the hill reads as a lump, not a cone. */
    private double lobe(double a) {
        return 1 + a2 * Math.sin(2 * a + p2) + a3 * Math.sin(3 * a + p3) + 0.04 * Math.sin(5 * a + p5);
    }

    /** Shape distance of relative column (x, z): its distance over the lobe, roughened by a small noise. */
    private double shape(int x, int z) {
        double d = Math.sqrt(x * x + z * z);
        if (d < 0.5) return 0;
        return d / lobe(Math.atan2(z, x)) + 1.2 * GroundMath.noise(seed ^ 0x6E57L, origin.getX() + x, origin.getZ() + z, 5)
                + 1.4 * GroundMath.noise(seed ^ 0x6E58L, origin.getX() + x, origin.getZ() + z, 11);
    }

    /** Whether relative column (x, z) is on the scree spur that runs north from the breach toward the Spire. */
    private boolean spur(int x, int z) {
        if (z > -4) return false;
        double half = 3.6 + 0.8 * (GroundMath.noise(seed ^ 0x5C2EFL, origin.getX(), origin.getZ() + z, 6) + 1) / 2 + (-z) * 0.04;
        return Math.abs(fromPath(x, z)) <= half;
    }

    /** The height of the way up at {@code z} blocks north of the socket: never more than a block down per block out. */
    private static int ramp(int z) {
        return -(int) Math.floor(Math.max(0, -z - (BOWL + 1)) * 0.8);
    }

    /** The highest the hill may stand at column (x, z), so that it leans back from the stair and never walls it in. */
    private int beside(int x, int z) {
        if (z >= 0) return Integer.MAX_VALUE;
        return ramp(z) + (int) Math.round(Math.max(0, Math.abs(fromPath(x, z)) - STAIR - 1) * 1.4);
    }

    /** Relative column z as the Spire counts it: 0 at its axis, growing toward the nest. */
    private static int fromSpire(int z) {
        return z + EndOverhaulConfig.perchOffset() - EndOverhaulConfig.spireOffset();
    }

    /**
     * The highest the hill may stand at column (x, z) so that it runs out before the Spire's ground: it was cut off there like a
     * cake, and the way up ended at the top of a wall (2026-12-23). Only the stair goes on, on a bank of its own.
     */
    private int foothill(int x, int z) {
        if (!EndOverhaulConfig.spire()) return Integer.MAX_VALUE;
        int sz = fromSpire(z);
        double out = Math.hypot(Math.max(0, Math.abs(x) - 15), Math.max(0, Math.max(sz - 19, -25 - sz)));
        double bank = ramp(z) - Math.max(0, Math.abs(fromPath(x, z)) - STAIR - 1.5) * 1.3;
        return (int) Math.round(Math.max(-rise - 2 + 1.9 * out, bank));
    }

    /** Whether column (x, z) is under the Spire's broken bridge, where the stair's bank may run on over the Spire's ground, clear of its tower and yard. */
    private boolean underBridge(int x, int z) {
        return Math.abs(x) <= 8 && fromSpire(z) >= 10 && z < -BOWL;
    }

    /** Whether column (x, z) of the spur is the First's stair or its kerb. */
    private boolean onStair(int x, int z) {
        return Math.abs(fromPath(x, z)) <= STAIR + 1;
    }

    /** How far relative column (x, z) lies east of the middle of the way up, which winds a little down the scree spur. */
    private double fromPath(int x, int z) {
        return x - 1.6 * GroundMath.noise(seed ^ 0x5C2EEL, origin.getX(), origin.getZ() + z, 9);
    }

    /** Height of the lip's crest toward angle {@code a}: 0 to about 4, with low notches where it has crumbled. */
    private double lipHeight(double a, int x, int z) {
        double n = Math.sin(3 * a + lipPhase) * 0.5 + Math.sin(7 * a + lipPhase * 2) * 0.3
                + 0.5 * GroundMath.noise(seed ^ 0x11BL, origin.getX() + x, origin.getZ() + z, 4);
        double h = 1.8 + 1.9 * n;
        if (spur(x, z) || spur(x, z - 2)) h = Math.min(h, 0); // the breach
        return Math.max(0, h);
    }

    /** The relative y of the top block of the nest's hill at relative column (x, z), or {@code Integer.MIN_VALUE} past its foot. */
    private int top(int x, int z) {
        double s = shape(x, z);
        if (s <= FLOOR) return -HOLLOW;
        if (s <= BOWL) {
            double t = (s - FLOOR) / (BOWL - FLOOR);
            return -HOLLOW + (int) Math.round(HOLLOW * Math.pow(t, 1.25));
        }
        double a = Math.atan2(z, x);
        if (z < 0 && onStair(x, z) && ramp(z) >= -rise - 1) return ramp(z);
        if (s <= LIP) {
            double bump = Math.sin(Math.PI * (s - BOWL) / (LIP - BOWL));
            // The sub-peak's ridge may climb over the lip on its side; elsewhere the massif is level with the lip's foot.
            return Math.min(beside(x, z), Math.max((int) Math.round(lipHeight(a, x, z) * bump), Math.min((int) Math.round(NestMassif.height(massif, x, z, 0, reach())), scanUp - 2)));
        }
        // The flanks: a massif, not a cone (ticket "nest"): stretched and lobed, a cliff side and a gentle skirt, a
        // sub-peak and shoulders, buttresses and gullies, shelves in a few sectors (see NestMassif).
        int wx = origin.getX() + x, wz = origin.getZ() + z;
        double h = NestMassif.height(massif, x, z, s - LIP, reach());
        // A little roughness on top: broad knolls. (Single outcrops of slate made the whole hill speckled, 2026-12-23.)
        double fade = Math.min(1, (s - LIP) / 3.0);
        h += GroundMath.noise(seed ^ 0x7A10L, wx, wz, 13) * 1.4 * fade;
        int y = Math.min((int) Math.round(h), scanUp - 2);
        // The spur: a walkable scree ridge, never more than a block down per block out.
        // The stair itself lies on that slope exactly, and where it cuts into the hill the cut's sides lean back.
        if (spur(x, z)) y = Math.max(y, ramp(z));
        y = Math.min(y, Math.min(beside(x, z), foothill(x, z)));
        return y < -rise - 1 || x * x + z * z > foot(rise) * foot(rise) ? Integer.MIN_VALUE : y;
    }

    /** Blocks from the perch past which the massif falls away fast, so the hill always ends inside {@link #foot}. */
    private double reach() {
        return foot(rise) - 8;
    }

    /**
     * Whether relative column (x, z) belongs to the Eyrie's other builds: the Spire's footprint, or the landing round the
     * Eyrie centre (the arrival room, the portal and the ring of chained halves). Nothing of the nest goes there.
     */
    private boolean offLimits(int x, int z) {
        int wx = origin.getX() + x, wz = origin.getZ() + z;
        if (EyrieGen.inSpire(seed, wx, wz, 1)) return true;
        double dz = z + EndOverhaulConfig.perchOffset(); // the Eyrie centre is perchOffset north of the perch
        return Math.sqrt(x * x + dz * dz) < io.github.rowena151.endoverhaul.rift.RiftLattice.EYRIE_RING + EyrieShrine.R + 8;
    }

    // ---- the hill ----

    /**
     * The hill: each column from the ground up to its top, of End Stone banded with Void Slate and Crusted End Stone;
     * its top is scorched rock, the lip raw stone. Above the hill's top (in its middle) any older ground is cut away so
     * the hollow is open. A column is only built where there is ground under it within reach, so the hill never hangs
     * over the void, and never on the Spire's footprint.
     */
    private void hill() {
        int foot = foot(rise);
        BlockState stone = Blocks.END_STONE.defaultBlockState();
        BlockState slate = ModGround.VOID_SLATE.get().defaultBlockState();
        for (int x = -foot; x <= foot; x++)
            for (int z = -foot; z <= foot; z++) {
                if (!inClip(x, 0, z)) continue;
                if (offLimits(x, z) && !underBridge(x, z)) continue;
                int top = top(x, z);
                if (top == Integer.MIN_VALUE) continue;
                double s = shape(x, z);
                if (s <= LIP + 1) fill(x, top + 1, z, x, scanUp, z, AIR); // open the hollow, whatever ground stood there
                int bottom = Integer.MIN_VALUE;
                for (int y = top; y >= -31 - rise; y--) {
                    BlockState under = level().getBlockState(at(x, y, z));
                    if (!under.isAir() && under.getFluidState().isEmpty() && !under.canBeReplaced()) {
                        bottom = y + 1;
                        break;
                    }
                }
                if (bottom == Integer.MIN_VALUE) continue;
                int wx = origin.getX() + x, wz = origin.getZ() + z;
                BlockState skin = surface(x, z, s, top);
                for (int y = Math.min(bottom, top); y <= top; y++) {
                    if (y == top) {
                        set(x, y, z, skin);
                        continue;
                    }
                    set(x, y, z, stratum(wx, y + origin.getY(), wz) ? slate : stone);
                }
            }
    }

    /**
     * Whether the hill's rock at height {@code y} is Void Slate rather than End Stone: beds two thick, ten apart, lying nearly
     * level and rolling over a long distance. The hill's skin follows them wherever it slopes, so each bed is one dark line that
     * runs all round the hill as a contour; when only sheer drops showed them the lines broke up into specks (2026-12-23).
     */
    private boolean stratum(int wx, int y, int wz) {
        return Math.floorMod(y + (int) Math.round(wx * 0.05 + wz * 0.03 + 2.5 * GroundMath.noise(seed ^ 0xB4DL, wx, wz, 28)), 10) <= 1;
    }

    /** How far the fire has run down from the lip toward angle {@code a}: tongues of many lengths, the longest halfway down the hill. */
    private double burnt(double a, int wx, int wz) {
        double tongue = 0.5 + 0.28 * Math.sin(5 * a + p5) + 0.22 * Math.sin(11 * a + p3);
        return 1.5 + 13 * tongue * tongue * tongue + 1.2 * GroundMath.noise(seed ^ 0x5C31L, wx, wz, 4);
    }

    /**
     * The top block of a hill column, so that the hill reads as one rock from afar (2026-12-23; five blocks in patches made it a
     * speckled heap): the hollow scorched with crusted drifts, its lip a crown of Void Slate, tongues of scorched rock running
     * down from the lip where the dragon's fire spilled over, and below that End Stone with its level beds of Void Slate. The
     * First's stair climbs the scree spur ({@link #stair}).
     */
    private BlockState surface(int x, int z, double s, int top) {
        int wx = origin.getX() + x, wz = origin.getZ() + z;
        if (s <= BOWL) return GroundMath.patchNoise(seed ^ 0x5EEDL, wx, wz, 6) < -0.35 ? ModGround.CRUSTED_END_STONE.get().defaultBlockState() : scorched();
        double a = Math.atan2(z, x);
        if (spur(x, z)) return ModLith.WORN_END_STONE.get().defaultBlockState();
        // The lip's own skin, except where the sub-peak's ridge has climbed over it (that is the massif's flank).
        if (s <= LIP && top <= (int) Math.round(lipHeight(a, x, z) * Math.sin(Math.PI * (s - BOWL) / (LIP - BOWL))))
            return top <= 0 ? scorched() : ModGround.VOID_SLATE.get().defaultBlockState();
        if (s - LIP < burnt(a, wx, wz)) return scorched();
        boolean flat = true;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            // three blocks out: a knob of the bed's own rock is dark all over, not a dark ring with a pale middle
            int t = top(x + 3 * d.getStepX(), z + 3 * d.getStepZ());
            flat &= t != Integer.MIN_VALUE && t >= top;
        }
        return !flat && stratum(wx, top + origin.getY(), wz) ? ModGround.VOID_SLATE.get().defaultBlockState() : Blocks.END_STONE.defaultBlockState();
    }

    /** The breath's mark on world column (wx, wz): the burn round this nest's perch (see {@link EyrieGen#burn}). */
    private BurnPattern.Mark burnAt(int wx, int wz) {
        return EyrieGen.burn(seed, java.util.List.<int[]>of(new int[] {origin.getX(), origin.getZ()}), wx, wz);
    }

    /** The hollow's floor: a skin of Void Slate under it, and a few blocks of Crying Obsidian, the breath's glassy drips. */
    private void hollowFloor() {
        BlockState slate = ModGround.VOID_SLATE.get().defaultBlockState();
        for (int x = -HILL_TOP; x <= HILL_TOP; x++)
            for (int z = -HILL_TOP; z <= HILL_TOP; z++) {
                if (!inClip(x, 0, z)) continue;
                double s = shape(x, z);
                if (s > BOWL - 0.5) continue;
                int top = top(x, z);
                set(x, top - 1, z, slate);
                double u = GroundMath.unit(seed, origin.getX() + x, 31, origin.getZ() + z);
                if (s > 1.5 && u < 0.015) set(x, top, z, Blocks.CRYING_OBSIDIAN.defaultBlockState());
            }
    }

    /**
     * The stair the First climbed to serve the dragon (docs/23), up the scree spur from the Spire to the breach: End Stone Brick
     * treads five wide between kerbs of Purpur. The dragon's tail has dragged over it for ages: treads are gone here and there,
     * more of the kerb, and in one place its claws took three furrows out from side to side, down to the slate.
     */
    private void stair() {
        int far = foot(rise);
        int torn = 13 + (int) (rand(1601) * 8);
        for (int z = -(int) BOWL; z >= -far; z--)
            for (int x = -8; x <= 8; x++) {
                if (!inClip(x, 0, z) || !spur(x, z) || offLimits(x, z) && !underBridge(x, z)) continue;
                int y = top(x, z);
                if (y == Integer.MIN_VALUE || level().getBlockState(at(x, y, z)).isAir() || !level().getBlockState(at(x, y + 1, z)).isAir()) continue;
                double off = fromPath(x, z), side = Math.abs(off);
                int wx = origin.getX() + x, wz = origin.getZ() + z;
                double u = GroundMath.unit(seed, wx, 1610, wz);
                if (side > STAIR + 1) continue;
                if (side > STAIR) {
                    if (GroundMath.unit(seed, off > 0 ? 1 : 0, 1611, wz >> 2) < 0.75) set(x, y, z, Blocks.PURPUR_BLOCK.defaultBlockState());
                    continue;
                }
                // three furrows a block wide, slanting over the stair
                int claw = -z + (int) Math.round(off * 0.7) - torn;
                if (claw == 0 || claw == 2 || claw == 4) {
                    set(x, y, z, ModGround.VOID_SLATE.get().defaultBlockState());
                    continue;
                }
                if (u < 0.12) continue;
                int down = top(x, z - 1);
                set(x, y, z, down != Integer.MIN_VALUE && down < y
                        ? Blocks.END_STONE_BRICK_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.SOUTH)
                        : u < 0.35 ? ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState() : Blocks.END_STONE_BRICKS.defaultBlockState());
            }
    }

    /** The socket: one block of bedrock flush in the hollow's floor, and clear air over it for the dragon and the Heart. */
    private void socket() {
        set(0, -HOLLOW - 1, 0, ModGround.VOID_SLATE.get().defaultBlockState());
        set(0, -HOLLOW, 0, Blocks.BEDROCK.defaultBlockState());
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++) fill(x, -HOLLOW + 1, z, x, scanUp, z, AIR);
    }

    // ---- the litter ----

    /**
     * Rock spurs: a few jagged fangs of Void Slate and End Stone leaning out of the lip, tapering, some snapped off. Never
     * in the breach.
     */
    private void spurs() {
        int n = 3 + (int) (rand(800) * 4);
        for (int i = 0; i < n; i++) {
            double a = (i + rand(810 + i) * 0.7) / n * Math.PI * 2 + rand(805) * Math.PI * 2;
            double r = (BOWL + 1.2 + rand(820 + i) * 2.5) * lobe(a);
            int bx = (int) Math.round(Math.cos(a) * r), bz = (int) Math.round(Math.sin(a) * r);
            if (spur(bx, bz) || spur(bx, bz - 3) || offLimits(bx, bz) || Math.abs(Math.atan2(bz, bx) + Math.PI / 2) < 0.35) continue;
            int base = top(bx, bz);
            if (base == Integer.MIN_VALUE) continue;
            int h = 4 + (int) (rand(830 + i) * 7);
            boolean snapped = rand(840 + i) < 0.35;
            if (snapped) h = Math.max(3, h * 2 / 3);
            double lean = 0.25 + rand(850 + i) * 0.4, twist = (rand(860 + i) - 0.5) * 0.6;
            double r0 = 1.4 + rand(870 + i) * 1.1;
            boolean obsidianFang = rand(880 + i) < 0.25;
            for (int k = -1; k <= h; k++) {
                double t = Math.max(0, k) / (double) h;
                double rk = r0 * Math.pow(1 - t, 0.8) + (snapped ? 0.6 : 0.15);
                double ox = Math.cos(a + twist * t) * lean * Math.max(0, k), oz = Math.sin(a + twist * t) * lean * Math.max(0, k);
                int ir = (int) Math.ceil(rk);
                for (int dx = -ir; dx <= ir; dx++)
                    for (int dz = -ir; dz <= ir; dz++) {
                        double fx = dx - (ox - Math.floor(ox)), fz = dz - (oz - Math.floor(oz));
                        if (fx * fx + fz * fz > rk * rk) continue;
                        int x = bx + (int) Math.floor(ox) + dx, z = bz + (int) Math.floor(oz) + dz;
                        // One rock per fang, so it reads as a stone and not a mix.
                        BlockState b = obsidianFang ? (Math.floorMod(k, 4) == 3 ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : Blocks.OBSIDIAN.defaultBlockState())
                                : ModGround.VOID_SLATE.get().defaultBlockState();
                        set(x, base + k, z, b);
                    }
            }
            // A snapped fang's top lies beside its stump.
            if (snapped) {
                double out = r + 3;
                int fx = (int) Math.round(Math.cos(a + 0.25) * out), fz = (int) Math.round(Math.sin(a + 0.25) * out);
                int g = top(fx, fz);
                if (g != Integer.MIN_VALUE) {
                    set(fx, g + 1, fz, ModGround.COBBLED_VOID_SLATE.get().defaultBlockState());
                    set(fx + 1, g + 1, fz, ModGround.VOID_SLATE.get().defaultBlockState());
                    set(fx, g + 2, fz, ModGround.VOID_SLATE.get().defaultBlockState());
                }
            }
        }
    }

    /**
     * Tors: two or three crags of bare rock standing out of the flanks and the lip's foot (weak spots 2026-12-18: break
     * the dome's silhouette), each one rock (Obsidian or Void Slate), rough-sided and
     * tapering, anchored down the slope. Never in the breach or on the Eyrie's other builds.
     */
    private void tors() {
        int n = 2 + (int) (rand(1500) * 2);
        for (int i = 0; i < n; i++) {
            double a = (i + rand(1510 + i) * 0.6) / n * Math.PI * 2 + rand(1505) * Math.PI * 2;
            if (Math.abs(Math.IEEEremainder(a + Math.PI / 2, Math.PI * 2)) < 0.5) continue; // the breach and the scree spur
            double r = (LIP + 4 + rand(1520 + i) * 9) * lobe(a);
            int bx = (int) Math.round(Math.cos(a) * r), bz = (int) Math.round(Math.sin(a) * r);
            if (spur(bx, bz) || offLimits(bx, bz)) continue;
            int base = top(bx, bz);
            if (base == Integer.MIN_VALUE) continue;
            double h = 5 + rand(1530 + i) * 5, rad = 2.0 + rand(1540 + i) * 1.5;
            double kind = rand(1550 + i);
            for (int dx = -4; dx <= 4; dx++)
                for (int dz = -4; dz <= 4; dz++) {
                    int x = bx + dx, z = bz + dz;
                    if (!inClip(x, 0, z) || offLimits(x, z) || spur(x, z)) continue;
                    int wx = origin.getX() + x, wz = origin.getZ() + z;
                    double dist = Math.sqrt(dx * dx + dz * dz) + 0.9 * GroundMath.noise(seed ^ (0x70A0L + i), wx, wz, 2);
                    if (dist > rad) continue;
                    double colH = h * (1 - Math.pow(dist / rad, 1.6)) + 1.2 * GroundMath.noise(seed ^ (0x70B0L + i), wx, wz, 2);
                    int g = top(x, z);
                    if (g == Integer.MIN_VALUE || colH < 0.5) continue;
                    int y1 = base + (int) Math.round(colH);
                    BlockState b = kind < 0.35 ? Blocks.OBSIDIAN.defaultBlockState() : ModGround.VOID_SLATE.get().defaultBlockState();
                    for (int y = g - 1; y <= y1; y++) set(x, y, z, b);
                }
        }
    }

    /** Whether the way in from the breach (north) runs through angle {@code a}, give or take {@code wide}. */
    private static boolean wayIn(double a, double wide) {
        return Math.abs(Math.IEEEremainder(a + Math.PI / 2, Math.PI * 2)) < wide;
    }

    /**
     * The ribs of something far bigger than the dragon, set upright round the hollow and curling in over it: thick at the
     * foot, thin at the tip, one in four snapped short. The breach stays open, and so does the air over the socket.
     */
    private void ribs() {
        int n = EndOverhaulConfig.nestRibs();
        double turn = rand(1200) * Math.PI * 2;
        for (int i = 0; i < n; i++) {
            double a = turn + (i + rand(1210 + i) * 0.35) / n * Math.PI * 2;
            if (wayIn(a, 0.6)) continue;
            double r = (BOWL + 1.6) * lobe(a), cos = Math.cos(a), sin = Math.sin(a);
            int foot = top((int) Math.round(cos * r), (int) Math.round(sin * r));
            if (foot == Integer.MIN_VALUE) continue;
            double h = 8 + rand(1220 + i) * 3, curl = Math.min(3.6 + rand(1230 + i), r - 4.2); // never over the socket
            boolean snapped = rand(1240 + i) < 0.25;
            double end = snapped ? 0.4 + rand(1250 + i) * 0.2 : 1;
            // Out a little from the foot, then up and over the hollow; walked finely, so the cells join.
            int px = Integer.MIN_VALUE, py = 0, pz = 0;
            for (double t = -0.15; t <= end; t += 0.02) {
                double out = r + Math.sin(Math.max(0, t) * Math.PI) * 1.1 - curl * Math.pow(Math.max(0, t), 2.2);
                int x = (int) Math.round(cos * out), z = (int) Math.round(sin * out), y = foot + (int) Math.round(h * Math.sin(Math.max(-0.2, t) * Math.PI / 2));
                if (x == px && y == py && z == pz) continue;
                boolean lies = px != Integer.MIN_VALUE && y == py;
                Direction.Axis axis = !lies ? Direction.Axis.Y : x != px ? Direction.Axis.X : Direction.Axis.Z;
                if (px != Integer.MIN_VALUE && y != py && (x != px || z != pz)) set(px, y, pz, bone(Direction.Axis.Y)); // face to face where it steps
                set(x, y, z, bone(axis));
                if (t < 0.45) set((int) Math.round(cos * (out + 1)), y, (int) Math.round(sin * (out + 1)), bone(axis)); // two deep at the foot
                px = x;
                py = y;
                pz = z;
            }
        }
    }

    /** The loot of an urn in the dragon's hoard. */
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> URN_LOOT = net.minecraft.resources.ResourceKey.create(
            net.minecraft.core.registries.Registries.LOOT_TABLE, io.github.rowena151.endoverhaul.EndOverhaul.id("pots/eyrie_nest"));

    /**
     * The hoard: what the dragon carried home, heaped against the back of the hollow, across from the breach, so a thief
     * has to pass the sleeper to reach it. Hoard Crystals, two urns, drums and carved stones of the End Cities.
     */
    private void spoils() {
        int n = EndOverhaulConfig.nestSpoils();
        java.util.Set<Long> taken = new java.util.HashSet<>();
        double back = Math.PI / 2 + (rand(1300) - 0.5) * 0.7; // south, give or take
        for (int i = 0; i < n; i++)
            for (int tries = 0; tries < 10; tries++) {
                int salt = 1310 + i * 16 + tries;
                double a = back + (rand(salt) - 0.5) * 1.5, d = (FLOOR + 1.2 + rand(salt + 5000) * (BOWL - FLOOR - 1.4)) * lobe(a);
                int x = (int) Math.round(Math.cos(a) * d), z = (int) Math.round(Math.sin(a) * d);
                if (x * x + z * z < 9 || !taken.add(BlockPos.asLong(x, 0, z))) continue;
                int y = top(x, z);
                if (y == Integer.MIN_VALUE) continue;
                switch (i % 6) {
                    case 0, 2 -> {
                        set(x, y + 1, z, crystal(x, y + 1, z));
                        if (i % 6 == 0) set(x, y + 2, z, crystal(x, y + 2, z));
                    }
                    case 1 -> urn(x, y + 1, z);
                    case 3 -> {
                        set(x, y + 1, z, Blocks.PURPUR_PILLAR.defaultBlockState());
                        set(x, y + 2, z, Blocks.PURPUR_PILLAR.defaultBlockState());
                        set(x, y + 3, z, Blocks.END_ROD.defaultBlockState());
                    }
                    case 4 -> set(x, y + 1, z, Blocks.PURPUR_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
                    default -> set(x, y + 1, z, io.github.rowena151.endoverhaul.registry.ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
                }
                break;
            }
    }

    private BlockState crystal(int x, int y, int z) {
        return io.github.rowena151.endoverhaul.hoard.HoardCrystalBlock.natural(seed, origin.getX() + x, y, origin.getZ() + z);
    }

    private void urn(int x, int y, int z) {
        if (!inClip(x, y, z)) return;
        BlockPos at = at(x, y, z);
        level().getChunk(at).removeBlockEntity(at);
        set(x, y, z, io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get().defaultBlockState());
        net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level(), RandomSource.create(seed ^ at.asLong()), at, URN_LOOT);
    }

    /**
     * Bones of something the dragon brought home: one or two half-buried rib cages on the flanks (a spine of bone along
     * the ground, ribs curling up and over on one side, some broken), and a few loose bones in the hollow's lip.
     */
    private void bones() {
        int cages = 1 + (rand(1000) < 0.5 ? 1 : 0);
        for (int i = 0; i < cages; i++) {
            double a = rand(1010 + i) * Math.PI * 2;
            double r = (LIP + 2 + rand(1020 + i) * 4) * lobe(a);
            int cx = (int) Math.round(Math.cos(a) * r), cz = (int) Math.round(Math.sin(a) * r);
            if (spur(cx, cz) || offLimits(cx, cz) || EyrieGen.inSpire(seed, origin.getX() + cx, origin.getZ() + cz, 8)) continue;
            // The spine runs roughly round the hill, along the slope; the ribs curl up the slope's side.
            double dir = a + Math.PI / 2 + (rand(1030 + i) - 0.5) * 0.8;
            int ux = (int) Math.round(Math.cos(dir)), uz = (int) Math.round(Math.sin(dir));
            if (ux == 0 && uz == 0) ux = 1;
            if (ux != 0 && uz != 0) uz = 0; // keep the spine on an axis so the bone blocks lie along it
            int vx = -uz, vz = ux; // the side the ribs curl toward
            if (vx * Math.cos(a) + vz * Math.sin(a) > 0) {
                vx = -vx;
                vz = -vz;
            }
            int len = 7 + (int) (rand(1040 + i) * 5);
            Direction.Axis spineAxis = ux != 0 ? Direction.Axis.X : Direction.Axis.Z;
            for (int k = -len / 2; k <= len / 2; k++) {
                int x = cx + ux * k, z = cz + uz * k;
                int g = ground(x, z);
                if (g == Integer.MIN_VALUE) continue;
                if (rand(1050 + i * 31 + k) < 0.12) continue; // a gap in the spine
                set(x, g, z, bone(spineAxis)); // half sunk: the spine lies in the ground
                if (Math.floorMod(k, 2) != 0 || Math.abs(k) > len / 2 - 1 || rand(1060 + i * 31 + k) < 0.25) continue;
                // A rib: out along the ground, up, and curling over toward the spine.
                int reach = 2 + (int) (rand(1070 + i * 31 + k) * 2);
                Direction.Axis side = vx != 0 ? Direction.Axis.X : Direction.Axis.Z;
                for (int j = 1; j <= reach; j++) {
                    int gj = ground(x + vx * j, z + vz * j);
                    if (gj != Integer.MIN_VALUE) set(x + vx * j, gj + 1, z + vz * j, bone(side));
                }
                int rx = x + vx * reach, rz = z + vz * reach, rg = ground(rx, rz);
                if (rg == Integer.MIN_VALUE) continue;
                int ry = rg + 1;
                int tall = 1 + (int) (rand(1080 + i * 31 + k) * 2);
                for (int y = 1; y <= tall; y++) set(rx, ry + y, rz, bone(Direction.Axis.Y));
                // the curl back over the spine, where it survives: inward and up a step at a time
                if (rand(1090 + i * 31 + k) < 0.7) {
                    set(rx - vx, ry + tall + 1, rz - vz, bone(side));
                    if (reach >= 3 && rand(1095 + i * 31 + k) < 0.6) set(rx - 2 * vx, ry + tall + 1, rz - 2 * vz, bone(side));
                }
            }
        }
    }

    private static BlockState bone(Direction.Axis axis) {
        return Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    /** The relative y of the top block of column (x, z) as built so far (scanning down), or {@code Integer.MIN_VALUE}. */
    private int ground(int x, int z) {
        BlockPos p = scan(x, scanUp, z);
        return p == null ? Integer.MIN_VALUE : p.getY() - origin.getY();
    }

    /** Fallen pillar shards: short broken lengths of obsidian pillar lying askew round the hill's foot. */
    private void shards() {
        int n = EndOverhaulConfig.nestPillarShards();
        for (int i = 0; i < n; i++) {
            double a = rand(5200 + i) * Math.PI * 2;
            double r = (LIP + rise * 0.9 + rand(5300 + i) * 8) * lobe(a);
            double dir = rand(5400 + i) * Math.PI * 2;
            int len = 3 + (int) (rand(5500 + i) * 5);
            for (int k = 0; k < len; k++) {
                int x = (int) Math.round(Math.cos(a) * r + Math.cos(dir) * k), z = (int) Math.round(Math.sin(a) * r + Math.sin(dir) * k);
                if (!inClip(x, 0, z) || spur(x, z) || offLimits(x, z)) continue;
                int y = ground(x, z);
                if (y == Integer.MIN_VALUE || !pileGround(level().getBlockState(at(x, y, z)))) continue;
                BlockState block = rand(5600 + i * 17 + k) < 0.2 ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : Blocks.OBSIDIAN.defaultBlockState();
                set(x, y, z, block); // half sunk
                // thinning toward a broken end, the far end lifted where it fell across the slope
                int px = (int) Math.round(-Math.sin(dir)), pz = (int) Math.round(Math.cos(dir));
                if (k < len - 1) set(x, y + 1, z, block);
                if (k < len - 2 && rand(5700 + i * 17 + k) < 0.7) set(x + px, y + 1, z + pz, block);
                if (k > 0 && k < len - 2 && rand(5800 + i * 17 + k) < 0.5) set(x - px, y + 1, z - pz, block);
                if (k % 3 == 0 && k < len - 2) set(x, y + 2, z, block);
            }
        }
    }

    /**
     * Shed scales: drifts of Scale Piles in the hollow where the dragon lies (deepest toward the middle, never on the
     * socket), and a few heaps on Worn End Stone down the flanks.
     */
    private void scalePiles() {
        for (int x = -HILL_TOP - 1; x <= HILL_TOP + 1; x++)
            for (int z = -HILL_TOP - 1; z <= HILL_TOP + 1; z++) {
                if (!inClip(x, 0, z) || x * x + z * z <= 2) continue;
                double s = shape(x, z);
                if (s > BOWL + 0.5) continue;
                int wx = origin.getX() + x, wz = origin.getZ() + z;
                double drift = GroundMath.patchNoise(seed ^ 0x5CA1EL, wx, wz, 4);
                if (drift < 0.42 - (BOWL - s) * 0.03) continue;
                int y = top(x, z);
                if (!pileGround(level().getBlockState(at(x, y, z))) || !level().getBlockState(at(x, y + 1, z)).isAir()) continue;
                int layers = drift > 0.7 ? 3 : drift > 0.55 ? 2 : 1;
                set(x, y + 1, z, ModDragon.SCALE_PILE.get().defaultBlockState().setValue(ScalePileBlock.LAYERS, layers));
            }
        int n = EndOverhaulConfig.nestScalePiles();
        BlockState worn = ModLith.WORN_END_STONE.get().defaultBlockState();
        for (int i = 0; i < n; i++) {
            double a = rand(6100 + i) * Math.PI * 2, r = (LIP + rand(6200 + i) * (rise + 4)) * lobe(a);
            int cx = (int) Math.round(Math.cos(a) * r), cz = (int) Math.round(Math.sin(a) * r);
            for (int x = cx - 2; x <= cx + 2; x++)
                for (int z = cz - 2; z <= cz + 2; z++) {
                    int dx = x - cx, dz = z - cz;
                    if (dx * dx + dz * dz > 2 + rand(6300 + i * 31 + dx * 7 + dz) * 3 || !inClip(x, 0, z) || offLimits(x, z)) continue;
                    BlockPos g = scan(x, scanUp, z);
                    if (g == null || !level().getBlockState(g.above()).isAir() || !pileGround(level().getBlockState(g))) continue;
                    int y = g.getY() - origin.getY();
                    set(x, y, z, worn);
                    int layers = dx * dx + dz * dz <= 1 ? 2 + (int) (rand(6400 + i) * 2) : 1;
                    set(x, y + 1, z, ModDragon.SCALE_PILE.get().defaultBlockState().setValue(ScalePileBlock.LAYERS, layers));
                }
        }
    }

    /** Loose rock on the flanks: single blocks and small heaps of Void Slate and End Stone tumbled down the slope. */
    private void rubble() {
        int foot = foot(rise);
        for (int x = -foot; x <= foot; x++)
            for (int z = -foot; z <= foot; z++) {
                if (!inClip(x, 0, z)) continue;
                int wx = origin.getX() + x, wz = origin.getZ() + z;
                double u = GroundMath.unit(seed, wx, 1200, wz);
                if (u > 0.003) continue;
                double s = shape(x, z);
                if (s < LIP + 1 || spur(x, z) || offLimits(x, z)) continue;
                int y = ground(x, z);
                if (y == Integer.MIN_VALUE || y < -rise - 6 || !level().getBlockState(at(x, y + 1, z)).isAir()) continue;
                if (!pileGround(level().getBlockState(at(x, y, z)))) continue;
                BlockState b = u < 0.0012 ? ModGround.COBBLED_VOID_SLATE.get().defaultBlockState() : u < 0.002 ? ModGround.VOID_SLATE.get().defaultBlockState()
                        : Blocks.END_STONE.defaultBlockState();
                set(x, y + 1, z, b);
                if (u < 0.0012) { // a small heap
                    set(x + 1, y + 1, z, ModGround.COBBLED_VOID_SLATE.get().defaultBlockState());
                    set(x, y + 1, z + 1, Blocks.END_STONE.defaultBlockState());
                    set(x, y + 2, z, ModGround.COBBLED_VOID_SLATE.get().defaultBlockState());
                }
            }
    }

    // ---- the ground round the hill ----

    /**
     * The nest's ground (T13): as far as the hill's foot can reach ({@link #roost()}), wherever the hill doesn't stand, open End Stone
     * and Grove soil takes the breath's burn ({@link EyrieGen#burn}), the same pattern the breath zone's scour lays
     * further out, so the burn fans run on unbroken from the hill into the zone. Nothing grows over it.
     */
    private void nestGround() {
        int radius = roost();
        BlockState worn = ModLith.WORN_END_STONE.get().defaultBlockState(), crusted = ModGround.CRUSTED_END_STONE.get().defaultBlockState();
        for (int x = -radius; x <= radius; x++)
            for (int z = -radius; z <= radius; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > radius || !inClip(x, 0, z) || offLimits(x, z) || top(x, z) != Integer.MIN_VALUE) continue; // the hill has its own skin
                BlockPos p = scan(x, scanUp, z);
                if (p == null || !level().getBlockState(p.above()).isAir()) continue;
                BlockState s = level().getBlockState(p);
                if (!s.is(Blocks.END_STONE) && !s.is(ModGround.END_GROUND)) continue;
                BlockState to = switch (burnAt(p.getX(), p.getZ())) {
                    case SCORCHED -> scorched();
                    case CRUSTED -> crusted;
                    case BLEACHED -> worn;
                    case NONE -> null;
                };
                if (to != null) level().setBlock(p, to, 2);
            }
    }

    /** Whether loose things (scales, rubble) may lie on this block: the hill's own ground. */
    private static boolean pileGround(BlockState s) {
        return s.is(Blocks.END_STONE) || s.is(ModGround.END_GROUND) || s.is(scorched().getBlock()) || s.is(ModLith.WORN_END_STONE.get())
                || s.is(ModGround.VOID_SLATE.get()) || s.is(ModGround.COBBLED_VOID_SLATE.get()) || s.is(ModGround.CRUSTED_END_STONE.get());
    }

    private static BlockState scorched() {
        return ModGround.SCORCHED_END_STONE.get().defaultBlockState();
    }

    /** The top non-air block of column (x, z) at or below dy, scanning down; null if none within reach. */
    private BlockPos scan(int x, int dy, int z) {
        BlockPos.MutableBlockPos p = at(x, dy, z).mutable();
        for (int k = 0; k < SCAN_DOWN + rise + scanUp - SCAN_UP && level().getBlockState(p).isAir(); k++) p.move(0, -1, 0);
        return level().getBlockState(p).isAir() ? null : p.immutable();
    }
}
