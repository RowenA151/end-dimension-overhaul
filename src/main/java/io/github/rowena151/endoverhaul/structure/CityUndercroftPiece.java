package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.city.CityPiece;
import io.github.rowena151.endoverhaul.city.CityState;
import io.github.rowena151.endoverhaul.city.EndCities;
import io.github.rowena151.endoverhaul.config.UndercroftConfig;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.dungeon.TrialVaultBlock;
import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModDungeons;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * The undercroft some End Cities have (Rowen 2026-12-22: "one repeatable vault room with a trial chamber they can have
 * sometimes"): a stair winds down from the middle of the base floor into a hall cut in the island, with a Trial Core among
 * four pillars and a Trial Vault on a dais at its far end. The core runs the {@code city_undercroft_*} themes, again and
 * again as any other. In a Domain City it is whole and lit; under a Decaying City it is worn, dim and partly fallen in.
 *
 * <p>Laid out in its own coordinates and turned as a whole ({@link #at}, {@link #set}): the stair's middle is the origin, at
 * the base floor's height; the hall runs away from it along +z. Laid out last, so it is cut through the finished base floor.
 */
public class CityUndercroftPiece extends RuinBuild implements CityPiece {
    /** The biome id its themes name in place of a real one: no other core ever takes them. */
    public static final String GROUND = "endoverhaul:end_city";
    /** The hall's floor below the base floor. */
    public static final int FLOOR = -13;
    /** The core's middle, and how far from it creatures come in: the hall reaches {@link #HALF} each way. */
    public static final int CORE_Z = 12, HALF = 7, REACH = 6;
    private static final int CEILING = FLOOR + 8, NEAR = CORE_Z - HALF, FAR = CORE_Z + HALF + 2; // the dais lies beyond where creatures come in
    /** The base floor's middle, where the stair comes up (local to its template). */
    private static final BlockPos STAIR_LOCAL = new BlockPos(4, 0, 4);
    /** Salts of the seed's rolls for this (CityState.roll). */
    private static final int CHANCE = 90, TURN = 91;
    private static final BlockState CHAIN = Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y);

    private final Rotation turn;
    private CityState state;

    CityUndercroftPiece(BlockPos origin, Rotation turn, long seed, CityState state) {
        super(ModCities.UNDERCROFT_PIECE.get(), origin, seed, box(origin, turn));
        this.turn = turn;
        this.state = state;
    }

    public CityUndercroftPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModCities.UNDERCROFT_PIECE.get(), tag);
        this.turn = Rotation.values()[Math.floorMod(tag.getInt("turn"), Rotation.values().length)];
        this.state = EndCities.read(tag);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putInt("turn", turn.ordinal());
        EndCities.write(tag, state);
    }

    private static BoundingBox box(BlockPos origin, Rotation turn) {
        return BoundingBox.fromCorners(origin.offset(new BlockPos(-HALF - 2, FLOOR - 1, -3).rotate(turn)), origin.offset(new BlockPos(HALF + 2, 3, FAR + 2).rotate(turn)));
    }

    // ---- laying out ----

    /** Adds the undercroft to a city being laid out at {@code start} if the seed gives it one and its island can hold it. */
    public static void plan(BlockPos start, Rotation rotation, CityState state, Structure.GenerationContext context, Consumer<StructurePiece> add) {
        if (!(context.chunkGenerator().getBiomeSource() instanceof io.github.rowena151.endoverhaul.worldgen.ClusterBiomeSource)) return; // a city placed elsewhere stays vanilla
        long seed = context.seed();
        if (CityState.roll(seed, start.getX(), start.getY(), start.getZ(), CHANCE) >= UndercroftConfig.chance()) return;
        BlockPos origin = start.offset(STAIR_LOCAL.rotate(rotation));
        int first = (int) (CityState.roll(seed, start.getX(), start.getY(), start.getZ(), TURN) * 4);
        for (int i = 0; i < 4; i++) {
            Rotation turn = Rotation.values()[(first + i) % 4];
            if (solid(origin, turn, context) < UndercroftConfig.solidGround()) continue;
            add.accept(new CityUndercroftPiece(origin, turn, seed, state));
            return;
        }
    }

    /**
     * The share of solid ground round and in the hall's place, over a grid of columns, from under its floor to over its
     * ceiling; none if any one column is more than half open, or a corner of the hall would stand out of a cliff.
     */
    private static double solid(BlockPos origin, Rotation turn, Structure.GenerationContext context) {
        int all = 0, solid = 0;
        for (int x = -HALF - 1; x <= HALF + 1; x += HALF + 1)
            for (int z : new int[] {NEAR - 1, CORE_Z, FAR + 1}) {
                BlockPos p = origin.offset(new BlockPos(x, 0, z).rotate(turn));
                NoiseColumn column = context.chunkGenerator().getBaseColumn(p.getX(), p.getZ(), context.heightAccessor(), context.randomState());
                int here = 0, height = CEILING + 1 - (FLOOR - 1) + 1;
                for (int y = FLOOR - 1; y <= CEILING + 1; y++) if (column.getBlock(origin.getY() + y).isSolid()) here++;
                if (here * 2 < height) return 0;
                all += height;
                solid += here;
            }
        return solid / (double) all;
    }

    /**
     * Whether an undercroft lies within {@code clear} blocks of {@code pos}: what grows in the rock (a geode, from the next
     * chunk) must not reach into it. Reads the region's own structure starts, as vanilla's decoration does: thread safe.
     */
    public static boolean near(WorldGenLevel level, BlockPos pos, int clear) {
        return near(level, pos, clear, net.minecraft.world.level.levelgen.structure.BuiltinStructures.END_CITY, CityUndercroftPiece.class);
    }

    /** Whether a {@code kind} of piece of {@code structure} lies within {@code clear} blocks of {@code pos}. */
    static boolean near(WorldGenLevel level, BlockPos pos, int clear, net.minecraft.resources.ResourceKey<Structure> structure, Class<? extends StructurePiece> kind) {
        var of = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).get(structure);
        if (of == null) return false;
        int cx = pos.getX() >> 4, cz = pos.getZ() >> 4;
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) {
                if (!level.hasChunk(cx + i, cz + j)) continue;
                for (long ref : level.getChunk(cx + i, cz + j).getReferencesForStructure(of)) {
                    ChunkPos p = new ChunkPos(ref);
                    if (!level.hasChunk(p.x, p.z)) continue; // farther than this step may read
                    var start = level.getChunk(p.x, p.z, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS).getStartForStructure(of);
                    if (start == null || !start.isValid()) continue;
                    for (StructurePiece piece : start.getPieces())
                        if (kind.isInstance(piece) && piece.getBoundingBox().inflatedBy(clear).isInside(pos)) return true;
                }
            }
        return false;
    }

    /** Where the Trial Core stands. */
    public BlockPos core() {
        return at(0, FLOOR + 1, CORE_Z);
    }

    /** Where the Trial Vault stands. */
    public BlockPos vault() {
        return at(0, FLOOR + 2, FAR - 1);
    }

    /** The foot of the stair, just inside the hall's way in. */
    public BlockPos foot() {
        return at(0, FLOOR + 1, NEAR - 2);
    }

    /** On top of the stair's post, level with the base floor's room: a light, or the city's Void Altar. */
    public BlockPos post() {
        return at(0, 1, 0);
    }

    /** The base floor beside the stair's head. */
    public BlockPos head() {
        return at(2, 1, -1);
    }

    @Override
    public CityState endoverhaul$cityState() {
        return state;
    }

    @Override
    public void endoverhaul$setCityState(CityState state) {
        this.state = state;
    }

    @Override
    public boolean endoverhaul$holdsAltar() {
        return false;
    }

    // ---- turned as a whole ----

    @Override
    protected BlockPos at(int x, int y, int z) {
        return origin.offset(new BlockPos(x, y, z).rotate(turn));
    }

    @Override
    protected void set(int x, int y, int z, BlockState s) {
        super.set(x, y, z, s.rotate(turn));
    }

    @Override
    protected List<BoundingBox> interiors() {
        return List.of(new BoundingBox(-1, FLOOR + 1, -1, 1, 3, 1), new BoundingBox(-1, FLOOR + 1, 2, 1, FLOOR + 5, NEAR - 1),
                new BoundingBox(-HALF, FLOOR + 1, NEAR, HALF, CEILING - 1, FAR));
    }

    // ---- the city's own stone ----

    private boolean worn() {
        return state == CityState.DECAYING;
    }

    /** A decision for the worn hall only: true in the whole one. */
    private boolean kept(int x, int y, int z, int salt, double share) {
        return !worn() || roll(x, y, z, salt) < share;
    }

    @Override
    protected BlockState wall(int x, int y, int z) {
        if (y == FLOOR + 1) return ModGround.VOID_SLATE_BRICKS.get().defaultBlockState();
        double r = patch(x, y, z, 23);
        if (r < (worn() ? 0.22 : 0.08)) return ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState();
        if (worn() && r > 0.8) return ModEndStone.MOSSY_END_STONE_BRICKS.get().defaultBlockState();
        return BRICKS;
    }

    @Override
    protected BlockState purpur(int x, int y, int z) {
        return worn() ? super.purpur(x, y, z) : PURPUR;
    }

    /** Pillars are amethyst in a Domain City, like all of its pillars, and purpur in a Decaying one. */
    @Override
    protected BlockState pillar(int x, int y, int z) {
        return worn() ? super.pillar(x, y, z) : Blocks.AMETHYST_BLOCK.defaultBlockState();
    }

    @Override
    protected BlockState rock(int x, int y, int z) {
        return END_STONE;
    }

    @Override
    protected BlockState loose() {
        return ModEndStone.END_COBBLESTONE.get().defaultBlockState();
    }

    @Override
    protected BlockState debris(int x, int y, int z) {
        double r = roll(x, y, z, 41);
        return r < 0.4 ? loose() : r < 0.7 ? ModCities.CRUMBLED_PURPUR.get().defaultBlockState() : wall(x, y, z);
    }

    private static BlockState lamp() {
        return ModTearPond.PALE_FROGLIGHT.get().defaultBlockState();
    }

    // ---- building ----

    @Override
    protected void build(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        encase(-HALF - 1, FLOOR, NEAR - 1, HALF + 1, CEILING, FAR + 1);
        encase(-2, FLOOR, -2, 2, -2, NEAR - 1);
        hall();
        stairwell();
        passage();
        arena();
        dais();
        if (worn()) ruin();
    }

    private void hall() {
        shell(-HALF - 1, FLOOR, NEAR - 1, HALF + 1, CEILING, FAR + 1);
        for (int x = -HALF; x <= HALF; x++)
            for (int z = NEAR; z <= FAR; z++) {
                int edge = HALF - Math.min(HALF - Math.abs(x), Math.min(z - NEAR, FAR - z));
                double d = Math.hypot(x, z - CORE_Z);
                set(x, FLOOR, z, edge == HALF ? ModGround.VOID_SLATE_BRICKS.get().defaultBlockState()
                        : d > 2.6 && d < 3.7 || x == 0 && z < CORE_Z ? ModGround.POLISHED_VOID_SLATE.get().defaultBlockState()
                        : d <= 2.6 ? purpur(x, FLOOR, z)
                        : edge == HALF - 1 ? purpur(x, FLOOR, z) : wall(x, FLOOR, z));
                // The ceiling: purpur coffers between beams of brick.
                if (Math.floorMod(x, 4) != 0 && Math.floorMod(z - CORE_Z, 4) != 0) set(x, CEILING, z, purpur(x, CEILING, z));
            }
        corbels(-HALF, NEAR, HALF, FAR, CEILING - 1);
        // The side walls: tall purple panes with a light behind them, between pilasters.
        for (int s = -1; s <= 1; s += 2) {
            Direction in = s < 0 ? Direction.EAST : Direction.WEST;
            for (int z : new int[] {CORE_Z - 6, CORE_Z - 2, CORE_Z + 2, CORE_Z + 6}) pilaster(HALF * s, z, FLOOR + 1, CEILING - 1, in);
            for (int bay = -4; bay <= 4; bay += 4)
                for (int y = FLOOR + 3; y <= FLOOR + 5; y++) {
                    int x = (HALF + 1) * s, z = CORE_Z + bay;
                    boolean pane = kept(x, y, z, 51, 0.6);
                    set(x, y, z, pane ? Blocks.PURPLE_STAINED_GLASS.defaultBlockState() : AIR);
                    set(x + s, y, z, y == FLOOR + 4 && kept(x, 0, z, 52, 0.4) ? lamp() : ModGround.VOID_SLATE_BRICKS.get().defaultBlockState());
                }
            for (int bay = -4; bay <= 4; bay += 4) {
                set((HALF + 1) * s, FLOOR + 2, CORE_Z + bay, purpur((HALF + 1) * s, FLOOR + 2, CORE_Z + bay));
                set((HALF + 1) * s, FLOOR + 6, CORE_Z + bay, purpur((HALF + 1) * s, FLOOR + 6, CORE_Z + bay));
            }
        }
    }

    /** Eight cells round a post, one step up on each side and a landing in each corner: four blocks a turn. */
    private void stairwell() {
        for (int y = FLOOR; y <= -1; y++)
            for (int x = -2; x <= 2; x++)
                for (int z = -2; z <= 2; z++) {
                    boolean wall = Math.max(Math.abs(x), Math.abs(z)) == 2;
                    set(x, y, z, wall || y == FLOOR ? wall(x, y, z) : AIR);
                }
        // The well's rim in the base floor, sound whatever has seeped or crumbled there, and open air over it.
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++) {
                boolean rim = Math.max(Math.abs(x), Math.abs(z)) == 2;
                set(x, 0, z, rim ? ModGround.POLISHED_VOID_SLATE.get().defaultBlockState() : AIR);
                if (!rim) for (int y = 1; y <= 3; y++) {
                    if (altarAt(x, y, z)) continue;
                    if (inClip(x, y, z)) level().getChunk(at(x, y, z)).removeBlockEntity(at(x, y, z));
                    set(x, y, z, AIR);
                }
            }
        int[][] ring = {{1, 1}, {1, 0}, {1, -1}, {0, -1}, {-1, -1}, {-1, 0}, {-1, 1}, {0, 1}};
        Direction[] up = {null, Direction.NORTH, null, Direction.WEST, null, Direction.SOUTH, null, Direction.EAST};
        int y = FLOOR;
        for (int i = 1; y < 0 || up[i % 8] == null; i++) {
            int[] c = ring[i % 8];
            Direction d = up[i % 8];
            if (d != null) set(c[0], ++y, c[1], stair(Blocks.PURPUR_STAIRS, d, false));
            else set(c[0], y, c[1], y == 0 ? ModGround.POLISHED_VOID_SLATE.get().defaultBlockState() : purpur(c[0], y, c[1]));
        }
        // The post in the middle carries the light down, and shows from the base floor that there is a way.
        for (y = FLOOR + 1; y <= 0; y++) set(0, y, 0, Math.floorMod(y, 4) == 3 && kept(0, y, 0, 53, 0.6) ? lamp() : pillar(0, y, 0));
        if (!altarAt(0, 1, 0)) set(0, 1, 0, Blocks.END_ROD.defaultBlockState());
    }

    /** The city's Void Altar, if it stands in the base floor's middle: it stays, on top of the post. */
    private boolean altarAt(int x, int y, int z) {
        return x == 0 && y == 1 && z == 0 && inClip(x, y, z) && level().getBlockState(at(x, y, z)).is(ModEnchanting.VOID_ALTAR.get());
    }

    /** Five high, so that a wave's leader (a Stilled, bigger than its kind) can follow anyone who backs into it. */
    private void passage() {
        for (int z = 2; z < NEAR; z++)
            for (int x = -2; x <= 2; x++)
                for (int y = FLOOR; y <= FLOOR + 6; y++) {
                    boolean open = Math.abs(x) <= 1 && y > FLOOR && y < FLOOR + 6;
                    if (open) set(x, y, z, AIR);
                    else if (y == FLOOR && Math.abs(x) <= 1) set(x, y, z, ModGround.POLISHED_VOID_SLATE.get().defaultBlockState());
                    else set(x, y, z, wall(x, y, z));
                }
        // Shoulders under the lintel, on the hall's side.
        set(-1, FLOOR + 5, NEAR - 1, stair(Blocks.PURPUR_STAIRS, Direction.WEST, true));
        set(1, FLOOR + 5, NEAR - 1, stair(Blocks.PURPUR_STAIRS, Direction.EAST, true));
        set(0, FLOOR + 6, NEAR - 1, ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
    }

    private void arena() {
        // Four pillars to fight round: cover from a shulker's bolts.
        for (int sx = -1; sx <= 1; sx += 2)
            for (int sz = -1; sz <= 1; sz += 2) {
                int x = 4 * sx, z = CORE_Z + 4 * sz;
                boolean broken = worn() && sx == brokenX() && sz < 0;
                int top = broken ? FLOOR + 3 : CEILING - 1;
                set(x, FLOOR, z, ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
                for (int y = FLOOR + 1; y <= top; y++) set(x, y, z, pillar(x, y, z));
                if (broken) continue;
                for (Direction d : Direction.Plane.HORIZONTAL)
                    set(x + d.getStepX(), CEILING - 1, z + d.getStepZ(), stair(Blocks.PURPUR_STAIRS, d.getOpposite(), true));
            }
        // Lights hung over the floor between the pillars, clear of any head.
        for (int[] c : new int[][] {{0, -4}, {0, 4}, {-4, 0}, {4, 0}}) {
            int x = c[0], z = CORE_Z + c[1];
            if (!kept(x, 0, z, 54, 0.5)) continue;
            set(x, CEILING - 1, z, CHAIN);
            set(x, CEILING - 2, z, lamp());
            set(x, CEILING - 3, z, Blocks.END_ROD.defaultBlockState().setValue(net.minecraft.world.level.block.EndRodBlock.FACING, Direction.DOWN));
        }
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++) set(x, FLOOR, CORE_Z + z, ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
        set(0, FLOOR + 1, CORE_Z, ModDungeons.TRIAL_CORE.get().defaultBlockState());
        if (inClip(0, FLOOR + 1, CORE_Z) && level().getBlockEntity(core()) instanceof TrialCoreBlockEntity core) {
            core.setGround(GROUND);
            core.setReach(REACH);
            core.setWild(); // a city is no satellite: the way to the dragon is not earned here
        }
    }

    /** The far end: two steps up to the vault, a round window over it and an urn either side. */
    private void dais() {
        for (int x = -3; x <= 3; x++)
            for (int z = FAR - 2; z <= FAR; z++) {
                boolean step = z == FAR - 2;
                if (Math.abs(x) == 3) set(x, FLOOR + 1, z, z == FAR ? pillar(x, FLOOR + 1, z) : stair(Blocks.PURPUR_STAIRS, x < 0 ? Direction.EAST : Direction.WEST, false));
                else set(x, FLOOR + 1, z, step ? stair(Blocks.PURPUR_STAIRS, Direction.SOUTH, false) : purpur(x, FLOOR + 1, z));
            }
        // A round window over the vault, a light behind it like the side walls' panes, in a ring of purpur.
        for (int x = -2; x <= 2; x++)
            for (int y = FLOOR + 3; y <= FLOOR + 7; y++) {
                int dx = Math.abs(x), dy = Math.abs(y - FLOOR - 5);
                if (dx + dy > 3) continue;
                boolean pane = dx <= 1 && dy <= 1;
                set(x, y, FAR + 1, !pane ? purpur(x, y, FAR + 1) : kept(x, y, FAR + 1, 51, 0.6) ? Blocks.PURPLE_STAINED_GLASS.defaultBlockState() : AIR);
                if (pane) set(x, y, FAR + 2, dx + dy == 0 ? lamp() : ModGround.VOID_SLATE_BRICKS.get().defaultBlockState());
            }
        set(0, FLOOR + 1, FAR - 1, ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
        set(0, FLOOR + 2, FAR - 1, ModDungeons.TRIAL_VAULT.get().defaultBlockState().setValue(TrialVaultBlock.FACING, Direction.NORTH));
        for (int s = -1; s <= 1; s += 2) {
            urn(2 * s, FLOOR + 2, FAR);
            for (int y = FLOOR + 2; y < CEILING; y++) set(3 * s, y, FAR, y == FLOOR + 5 && kept(3 * s, y, FAR, 55, 0.6) ? lamp() : pillar(3 * s, y, FAR));
        }
    }

    private void urn(int x, int y, int z) {
        set(x, y, z, ModEndStone.FIRST_URN.get().defaultBlockState());
        if (inClip(x, y, z)) net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level(), RandomSource.create(seed ^ at(x, y, z).asLong()), at(x, y, z), RiftCryptPiece.POT_LOOT);
    }

    /** Which side's near pillar broke when its corner of the ceiling came down. */
    private int brokenX() {
        return rand(56) < 0.5 ? -1 : 1;
    }

    private void ruin() {
        caveIn(5 * brokenX(), NEAR + 1, FLOOR, CEILING, 1);
        cobwebs(-HALF, NEAR, HALF, FAR, CEILING - 2, 0.06);
        candles(-2, FLOOR + 1, NEAR, 57);
        candles(2, FLOOR + 1, NEAR, 58);
        candles(-1, FLOOR + 2, FAR, 59);
        candles(1, FLOOR + 2, FAR, 60);
    }
}
