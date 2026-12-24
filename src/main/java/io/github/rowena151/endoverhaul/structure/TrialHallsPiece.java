package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.CrackedVaultBlock;
import io.github.rowena151.endoverhaul.block.CrackedVaultBlockEntity;
import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.dungeon.ArenaStyle;
import io.github.rowena151.endoverhaul.dungeon.HallsPurpose;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.dungeon.TrialHalls;
import io.github.rowena151.endoverhaul.dungeon.TrialHalls.Chamber;
import io.github.rowena151.endoverhaul.dungeon.TrialHalls.Kind;
import io.github.rowena151.endoverhaul.dungeon.TrialVaultBlock;
import io.github.rowena151.endoverhaul.dungeon.WarrenTune;
import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModDungeons;
import io.github.rowena151.endoverhaul.entity.Shellward;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModLith;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.rift.RiftExtras;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * One room of a trial dungeon under an island ({@link TrialHalls}, Rowen 2026-12-22): the entrance's court and stair, a hall,
 * a side room or a Trial chamber, built in its own frame (x across, z into the room, y over its door's floor) and turned as a
 * whole. Its shape is the plan's; its stone, lamps and growth are its {@link ArenaStyle}'s ({@link HallsLook}), so the dungeon
 * looks like the ground it lies under and its core runs that ground's themes.
 *
 * <p>Every room carries the insides and doorways of all the others ({@link #opens}), so no wall or rock of one ever closes
 * another, and is wrapped in rock wherever a cave or the void reached its walls. Written through the clipped setter from
 * seeded numbers alone: safe in parallel world generation.
 */
public class TrialHallsPiece extends RuinBuild {
    public static final ResourceKey<LootTable> VAULT_LOOT = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("vault/trial_halls"));
    public static final ResourceKey<LootTable> POT_LOOT = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("pots/trial_halls"));
    /** The entrance's court, in the first room's frame: its middle, its radius, and where the gate home stands. */
    public static final int COURT = -6, COURT_R = 5, GATE = -8;
    /** Rock laid round a room where there is none, and how far it hangs under one that has nothing below. */
    private static final int SKIN = 3, KEEL = 11;

    final TrialHalls.Room room;
    final Rotation turn;
    private final ArenaStyle style;
    final boolean alive;
    private final boolean keys;
    final List<BoundingBox> opens;
    private final UUID pair;
    private final String ref;
    final HallsLook look;
    /** What the place was made for, and who lives there now. */
    final HallsPurpose purpose;

    TrialHallsPiece(BlockPos start, long seed, TrialHalls.Room room, List<BoundingBox> opens, ArenaStyle style, boolean alive, boolean keys, RiftExtras.Extra gate) {
        this(ModDungeons.TRIAL_HALLS_PIECE.get(), start, seed, room, opens, style, HallsLook.of(style), alive, keys, gate);
    }

    /** {@code style} may be null for a piece that tells its core and its look itself. */
    TrialHallsPiece(StructurePieceType type, BlockPos start, long seed, TrialHalls.Room room, List<BoundingBox> opens, ArenaStyle style, HallsLook look, boolean alive, boolean keys, RiftExtras.Extra gate) {
        super(type, start.offset(room.x(), room.y(), room.z()), seed, bounds(start, room));
        this.room = room;
        this.turn = Rotation.values()[room.dir()];
        this.style = style;
        this.alive = alive;
        this.keys = keys;
        this.opens = opens;
        this.pair = gate == null ? null : gate.pair(seed);
        this.ref = gate == null ? "" : gate.ref();
        this.look = look;
        this.purpose = HallsPurpose.of(style);
    }

    public TrialHallsPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        this(ModDungeons.TRIAL_HALLS_PIECE.get(), tag, ArenaStyle.of(tag.getString("style")), HallsLook.of(ArenaStyle.of(tag.getString("style"))));
    }

    TrialHallsPiece(StructurePieceType type, CompoundTag tag, ArenaStyle style, HallsLook look) {
        super(type, tag);
        List<TrialHalls.Exit> exits = new ArrayList<>();
        int[] e = tag.getIntArray("exits");
        for (int i = 0; i + 3 < e.length; i += 4) exits.add(new TrialHalls.Exit(e[i], e[i + 1], e[i + 2], e[i + 3]));
        String chamber = tag.getString("chamber");
        this.room = new TrialHalls.Room(Kind.valueOf(tag.getString("kind")), chamber.isEmpty() ? null : Chamber.valueOf(chamber),
                Math.floorMod(tag.getInt("dir"), 4), 0, 0, 0, tag.getInt("parent"), tag.getInt("salt"), exits);
        this.turn = Rotation.values()[room.dir()];
        this.style = style;
        this.alive = tag.getBoolean("alive");
        this.keys = tag.getBoolean("keys");
        this.opens = new ArrayList<>();
        int[] o = tag.getIntArray("opens");
        for (int i = 0; i + 5 < o.length; i += 6) opens.add(new BoundingBox(o[i], o[i + 1], o[i + 2], o[i + 3], o[i + 4], o[i + 5]));
        this.pair = tag.hasUUID("pair") ? tag.getUUID("pair") : null;
        this.ref = tag.getString("ref");
        this.look = look;
        this.purpose = HallsPurpose.of(style);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putString("kind", room.kind().name());
        tag.putString("chamber", room.chamber() == null ? "" : room.chamber().name());
        tag.putInt("dir", room.dir());
        tag.putInt("parent", room.parent());
        tag.putInt("salt", room.salt());
        tag.putIntArray("exits", room.exits().stream().flatMapToInt(x -> java.util.stream.IntStream.of(x.u(), x.v(), x.y(), x.turn())).toArray());
        if (style != null) tag.putString("style", style.ground());
        tag.putBoolean("alive", alive);
        tag.putBoolean("keys", keys);
        tag.putIntArray("opens", opens.stream().flatMapToInt(b -> java.util.stream.IntStream.of(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ())).toArray());
        if (pair != null) tag.putUUID("pair", pair);
        tag.putString("ref", ref);
    }

    /** All rooms of a dungeon, whose court's way down starts at {@code start}. {@code gate}: the gate home's pair, null for a free-standing one. */
    public static List<TrialHallsPiece> of(BlockPos start, long seed, List<TrialHalls.Room> rooms, ArenaStyle style, boolean alive, RiftExtras.Extra gate) {
        List<BoundingBox> opens = opens(start, rooms);
        for (TrialHalls.Room r : rooms) for (BoundingBox b : HallsPassage.cuts(HallsPurpose.of(style), r)) {
            Rotation t = Rotation.values()[r.dir()];
            BlockPos at = start.offset(r.x(), r.y(), r.z());
            opens.add(BoundingBox.fromCorners(at.offset(new BlockPos(b.minX(), b.minY(), b.minZ()).rotate(t)), at.offset(new BlockPos(b.maxX(), b.maxY(), b.maxZ()).rotate(t))));
        }
        List<TrialHallsPiece> out = new ArrayList<>();
        boolean first = true;
        for (TrialHalls.Room r : rooms) {
            // only the first chamber past a satellite's gate pays Threshold Keys: a second one is a second prize, not a second key
            out.add(new TrialHallsPiece(start, seed, r, opens, style, alive, gate != null && first, r.parent() < 0 || r.chamber() != null ? gate : null));
            if (r.chamber() != null) first = false;
        }
        return out;
    }

    /** The insides and doorways of {@code rooms}. */
    static List<BoundingBox> opens(BlockPos start, List<TrialHalls.Room> rooms) {
        List<BoundingBox> opens = new ArrayList<>();
        for (TrialHalls.Room r : rooms) {
            opens.add(world(start, r.inside()));
            if (r.parent() >= 0) opens.add(world(start, r.door()));
        }
        return opens;
    }

    private static BoundingBox world(BlockPos start, TrialHalls.Box b) {
        return new BoundingBox(start.getX() + b.x0(), start.getY() + b.y0(), start.getZ() + b.z0(), start.getX() + b.x1(), start.getY() + b.y1(), start.getZ() + b.z1());
    }

    static BoundingBox bounds(BlockPos start, TrialHalls.Room room) {
        if (room.kind() == Kind.STAIR) return world(start, room.inside()).inflatedBy(3);
        BoundingBox in = world(start, room.inside()).inflatedBy(SKIN + 1);
        BoundingBox b = new BoundingBox(in.minX(), in.minY() - KEEL, in.minZ(), in.maxX(), in.maxY() + 1, in.maxZ());
        if (room.parent() >= 0) return b;
        Rotation t = Rotation.values()[room.dir()];
        int r = COURT_R + 3;
        return BoundingBox.encapsulatingBoxes(List.of(b, BoundingBox.fromCorners(start.offset(new BlockPos(-r, -14, COURT - r).rotate(t)), start.offset(new BlockPos(r, 9, 8).rotate(t))))).orElse(b);
    }

    // ---------------------------------------------------------------- what others ask

    /** Whether some dungeon's halls, or a city's undercroft, lie within {@code clear} blocks of {@code pos} (world gen: nothing that grows in the rock may reach into them). */
    public static boolean near(WorldGenLevel level, BlockPos pos, int clear) {
        return CityUndercroftPiece.near(level, pos, clear, WildDungeonStructure.KEY, TrialHallsPiece.class)
                || CityUndercroftPiece.near(level, pos, clear, RiftOutpostStructure.KEY, TrialHallsPiece.class)
                || CityUndercroftPiece.near(level, pos, clear, net.minecraft.world.level.levelgen.structure.BuiltinStructures.END_CITY, CityUndercroftPiece.class);
    }

    /** The rooms of the dungeon that starts in chunk (cx, cz), its entrance first; empty when none does, or an open arena. */
    public static List<TrialHallsPiece> in(net.minecraft.server.level.ServerLevel level, int cx, int cz) {
        List<TrialHallsPiece> out = new ArrayList<>();
        for (var start : level.getChunk(cx, cz, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS).getAllStarts().values())
            for (var piece : start.getPieces()) if (piece instanceof TrialHallsPiece t) out.add(t);
        return out;
    }

    public Kind kind() {
        return room.kind();
    }

    /** The room's open space: every cell of it lies in here. */
    public BoundingBox inside() {
        BlockPos a = at(-room.half(), 1 - room.low(), 0), b = at(room.half(), room.high(), room.len() - 1);
        return BoundingBox.fromCorners(a, b);
    }

    /** The Trial chamber's kind; null for any other room. */
    public Chamber chamber() {
        return room.chamber();
    }

    public ArenaStyle style() {
        return style;
    }

    /** Where the Trial Core stands, or null. */
    public BlockPos core() {
        Chamber c = room.chamber();
        return c == null ? null : at(0, TrialHalls.coreFloor(c) + 1, c.coreV());
    }

    /** Where the Trial Vault stands, or null. */
    public BlockPos vault() {
        Chamber c = room.chamber();
        return c == null ? null : at(0, TrialHalls.vaultFloor(c) + 1, c.vaultV());
    }

    /** Where this side room's Cracked Vault stands, or null. */
    public BlockPos lesserVault() {
        int[] p = lesser();
        return p == null ? null : at(p[0], p[1], p[2]);
    }

    /** Where the walled-up store's vault stands, or null. */
    public BlockPos voice() {
        return room.kind() == Kind.VOICE ? at(0, 1, WarrenTune.VAULT_V) : null;
    }

    /** In front of whichever vault this room holds, or null: where one stands to open it. */
    public BlockPos before() {
        int[] p = lesser();
        if (p != null) return room.kind() == Kind.CELLS ? at(p[0] - 1, 1, p[2]) : at(p[0], 1, p[2] - 1 - (p[1] - 1));
        Chamber c = room.chamber();
        return c == null ? null : at(0, TrialHalls.vaultFloor(c) + 1, c.vaultV() - 1);
    }

    /** The court before the way down, on its floor: the first room's only. */
    public BlockPos court() {
        return at(0, 1, COURT + 2);
    }

    /** A point of this room's frame in the world: u across it from its middle, y over its door's floor block, v in from its way in. */
    public double[] spot(double u, double y, double v) {
        double[] t = switch (room.dir()) {
            case 0 -> new double[] {u, v};
            case 1 -> new double[] {-v, u};
            case 2 -> new double[] {-u, -v};
            default -> new double[] {v, -u};
        };
        return new double[] {origin.getX() + 0.5 + t[0], origin.getY() + y, origin.getZ() + 0.5 + t[1]};
    }

    /** Just inside the way in. */
    public BlockPos doorway() {
        return at(0, 1, 0);
    }

    // ---------------------------------------------------------------- its own frame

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
        return opens;
    }

    /** Whether some room's inside or doorway holds this cell. */
    @Override
    protected boolean inside(int x, int y, int z) {
        BlockPos p = at(x, y, z);
        for (BoundingBox b : opens) if (b.isInside(p)) return true;
        return false;
    }

    private static BlockState b(Block block) {
        return block.defaultBlockState();
    }

    // ---------------------------------------------------------------- stone

    @Override
    protected BlockState wall(int x, int y, int z) {
        double r = patch(x, y, z, 23);
        if (r < 0.14) return b(ModEndStone.CRACKED_END_STONE_BRICKS.get());
        return r > 0.86 ? b(ModEndStone.MOSSY_END_STONE_BRICKS.get()) : super.wall(x, y, z);
    }

    /** A wall's block {@code up} courses over the floor in front of it: a dado of the look's own stone, End Stone bricks over it. */
    BlockState course(int x, int y, int z, int up) {
        if (room.chamber() == Chamber.CAVERN) return patch(x, y, z, 24) < 0.25 ? b(ModEndStone.END_COBBLESTONE.get()) : END_STONE;
        BlockState past = past(x, y, z, up);
        if (past != null) return past;
        if (up <= 2 && patch(x, y, z, 25) > (look.mossy() ? 0.55 : 0.12)) return look.dado();
        if (room.chamber() != null && up == 6) return look.accent(); // a band round the tall rooms
        return wall(x, y, z);
    }

    /** What happened here, where it is written on the walls: null for nothing. */
    private BlockState past(int x, int y, int z, int up) {
        return switch (purpose) {
            // the liquid stood this high for so long that it left a line
            case SETTLING -> up <= 3 ? patch(x, y, z, 27) < (look.mossy() ? 0.55 : 0.8) ? look.dado() : null : up == 4 ? b(ModLith.WORN_END_STONE.get()) : null;
            // soot, thicker toward the roof
            case FORGE -> up >= 3 && patch(x, y, z, 27) < 0.12 * (up - 2) ? b(ModGround.SCORCHED_END_STONE_BRICKS.get()) : null;
            // the tower's weight came down through it
            case FOOTING -> patch(x, y, z, 27) < 0.3 ? up <= 2 ? b(ModCities.CRUMBLED_PURPUR.get()) : b(ModEndStone.CRACKED_END_STONE_BRICKS.get()) : null;
            // built the other way up: the foot of the wall runs under the ceiling
            case INVERTED -> room.kind() == Kind.FLIGHT || room.kind() == Kind.WELL || room.kind() == Kind.STEPS ? null : y >= room.high() - 1 ? look.dado() : up <= 2 ? wall(x, y, z) : null;
            default -> null;
        };
    }

    @Override
    protected BlockState pillar(int x, int y, int z) {
        return look.pillar();
    }

    @Override
    protected BlockState rock(int x, int y, int z) {
        return roll(x, y, z, 17) < 0.12 ? b(ModEndStone.END_COBBLESTONE.get()) : END_STONE;
    }

    @Override
    protected BlockState loose() {
        return b(ModEndStone.END_COBBLESTONE.get());
    }

    @Override
    protected BlockState debris(int x, int y, int z) {
        double r = roll(x, y, z, 41);
        return r < 0.45 ? loose() : r < 0.7 ? END_STONE : wall(x, y, z);
    }

    @Override
    protected Block trimStairs() {
        return look.stairs();
    }

    @Override
    protected Block capitalStairs() {
        return look.stairs();
    }

    @Override
    protected Block plinthSlab() {
        return look.slab();
    }

    boolean lit(int x, int y, int z) {
        return roll(x, y, z, 54) < DungeonConfig.arenaLights(alive);
    }

    /** Whether this floor lies at the foot of a wall. */
    boolean edge(int u, int v) {
        return !open(u + 1, v) || !open(u - 1, v) || !open(u, v + 1) || !open(u, v - 1);
    }

    BlockState chain() {
        return b(Blocks.CHAIN).setValue(ChainBlock.AXIS, Direction.Axis.Y);
    }

    int floor(int u, int v) {
        return TrialHalls.floor(room, u, v);
    }

    boolean open(int u, int v) {
        return floor(u, v) != TrialHalls.ROCK;
    }

    /** Whether (u, v) lies on the way between this room's doors, where nothing may stand. */
    boolean way(int u, int v) {
        if (Math.abs(u) <= 1 && v <= room.len() / 2 + 1) return true;
        for (TrialHalls.Exit x : room.exits())
            if (x.turn() == 0 ? Math.abs(u) <= 1 : Math.abs(v - x.v()) <= 1 && (x.u() > 0 ? u >= -1 : u <= 1)) return true;
        return false;
    }

    // ---------------------------------------------------------------- building

    @Override
    protected void build(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        if (room.parent() < 0 && room.kind() != Kind.STAIR) paveCourt();
        if (room.kind() == Kind.WELL) well();
        else if (room.kind() != Kind.STAIR) rough();
        if (room.parent() >= 0) archway();
        switch (room.kind()) {
            case FLIGHT -> flight();
            case WELL -> {}
            case HALLWAY, STEPS -> hall();
            case GALLERY -> gallery();
            case JUNCTION -> junction();
            case SHRINE -> shrine();
            case STORE -> store();
            case POOL -> pool();
            case CELLS -> cells();
            case FALLEN -> fallen();
            case CHAMBER -> furnish();
            case WORK -> work();
            case DEN -> HallsDen.settle(this);
            case VOICE -> HallsVoice.wall(this);
            default -> more();
        }
        dress();
        HallsDen.traces(this);
    }

    /** Builds a kind of room only some dungeons have. */
    void more() {}

    /** A last hand laid on any room. */
    void dress() {}

    /** Furnishes a chamber only some dungeons have. */
    void moreFurnish(int m) {}

    /** The room as the plan has it: floors, open air, walls and ceiling, and rock round it all where there was none. */
    private void rough() {
        int half = room.half(), len = room.len(), low = -room.low(), top = room.high() + 1;
        boolean surface = room.parent() < 0;
        for (int u = -half - SKIN; u <= half + SKIN; u++)
            for (int v = -SKIN; v < len + SKIN; v++) {
                if (!nearClip(u, v, 0)) continue;
                int f = floor(u, v);
                keel(u, v, low - 2);
                if (f != TrialHalls.ROCK) {
                    int c = TrialHalls.ceiling(room, u, v), climbs = TrialHalls.climbs(room, u, v);
                    boolean sky = surface && v <= 4;
                    for (int y = low - 1; y < f; y++) solidify(u, y, v, y == f - 1);
                    set(u, f, v, climbs >= 0 ? stair(look.stairs(), Direction.from2DDataValue(climbs), false) : tread(u, f, v));
                    for (int y = f + 1; y < (sky ? 8 : c); y++) set(u, y, v, AIR);
                    if (sky) continue;
                    set(u, c, v, room.chamber() == Chamber.CAVERN ? rock(u, c, v) : flipped() ? paved(u, c, v) : wall(u, c, v));
                    if (flipped()) dais(u, c, v);
                    for (int y = c + 1; y <= Math.max(top, c) + mound(u, v); y++) seal(u, y, v);
                    continue;
                }
                // a wall where an open cell lies beside it, rock behind that
                int beside = beside(u, v);
                int out = Math.max(Math.max(Math.abs(u) - half, 0), Math.max(-v, v - len + 1));
                int from = surface ? -TrialHalls.DEPTH : low, up = surface ? Math.min(0, slope(v) + top + 1) : top + 1;
                for (int y = (surface ? slope(v) : from) - 2; y <= up; y++) {
                    if (inside(u, y, v) && out > 0) continue;
                    if (beside != TrialHalls.ROCK) set(u, y, v, course(u, y, v, y - beside));
                    else if (out <= 1 || out == 2 && patch(u, y, v, 61) < 0.75 || out == 3 && patch(u, y, v, 61) < 0.4) seal(u, y, v);
                }
            }
    }

    // ---------------------------------------------------------------- the wrong way up

    /** Whether this room was built on its ceiling (docs/23, the Upturned): the paving, the steps and the lamp posts overhead, beams, capitals and chandeliers underfoot. The ways down are for whoever walks in, and stand as they should. */
    boolean flipped() {
        return purpose == HallsPurpose.INVERTED && room.kind() != Kind.FLIGHT && room.kind() != Kind.WELL && room.kind() != Kind.STEPS && room.chamber() != Chamber.CAVERN;
    }

    /** The paving overhead: the look's floor, worn where they would have walked, with the way through it and a ring where a core would stand. */
    private BlockState paved(int u, int y, int v) {
        Chamber c = room.chamber();
        if (u == 0 || c != null && Math.abs(Math.hypot(u, v - c.coreV()) - 3) < 0.5) return look.accent();
        // plain, for Suspended End Stone shows its crystal from below; and cut, or the veins that come after would take it for rock
        return patch(u, y, v, 26) < 0.16 ? b(ModEndStone.END_COBBLESTONE.get()) : b(ModEndStone.END_STONE_SLAB.get()).setValue(SlabBlock.TYPE, SlabType.DOUBLE);
    }

    /** How far what they laid on the ceiling hangs under it at (u, v): a chamber's own platform or terrace, the other way up. */
    private int hung(int u, int v) {
        if (!flipped() || room.chamber() == null) return 0;
        int w = v - room.chamber().coreV(), au = Math.abs(u), aw = Math.abs(w), far = Math.max(au, aw);
        return switch (room.chamber()) {
            case PLATFORM -> far <= 4 ? 2 : Math.min(au, aw) <= 1 && far <= 6 ? 7 - far : 0;
            case PIT -> far <= 3 ? 1 : 0;
            // over the low side, so that there is headroom under it
            case TERRACE -> u <= -5 ? 3 : u <= -2 && aw >= 5 && aw <= 7 ? -u - 1 : 0;
            default -> 0;
        };
    }

    private void dais(int u, int c, int v) {
        int h = hung(u, v), w = room.chamber() == null ? 0 : v - room.chamber().coreV(), au = Math.abs(u), aw = Math.abs(w);
        if (h == 0) return;
        boolean stairs = room.chamber() == Chamber.PLATFORM && Math.max(au, aw) > 4 || room.chamber() == Chamber.TERRACE && u > -5;
        boolean lip = hung(u + 1, v) < h || hung(u - 1, v) < h || hung(u, v + 1) < h || hung(u, v - 1) < h;
        Direction in = room.chamber() == Chamber.TERRACE ? Direction.WEST : au > aw ? u > 0 ? Direction.WEST : Direction.EAST : w > 0 ? Direction.NORTH : Direction.SOUTH;
        for (int i = 1; i <= h; i++)
            set(u, c - i, v, i < h ? course(u, c - i, v, 3) : stairs ? stair(look.stairs(), in, true) : lip ? look.accent() : paved(u, c - i, v));
    }

    /** The lowest block over (u, v), whatever hangs there counted in. */
    int roof(int u, int v) {
        return TrialHalls.ceiling(room, u, v) - hung(u, v);
    }

    /** A door of theirs in the wall at v, its sill on the ceiling and its arch at the bottom, walled up behind: nobody but a Shulker ever went through it. */
    private void doorAbove(int v, int in) {
        int c = roof(0, v + in), high = doorHigh(), behind = v - in;
        if (c - high - 1 < 4) return;
        boolean deep = true;
        for (int u = -2; u <= 2; u++) for (int y = c - high - 1; y < c; y++) {
            if (inside(u, y, v)) return;
            deep &= !inside(u, y, behind);
        }
        for (int u = -2; u <= 2; u++) for (int y = c - high - 1; y < c; y++) {
            boolean way = Math.abs(u) <= TrialHalls.DOOR_HALF && y >= c - high;
            if (way) {
                BlockState fill = roll(u, y, v, 77) < 0.5 ? b(ModEndStone.CRACKED_END_STONE_BRICKS.get()) : b(ModEndStone.END_COBBLESTONE.get());
                set(u, y, v, deep ? AIR : fill);
                if (deep) set(u, y, behind, fill);
            } else set(u, y, v, y < c - high ? look.accent() : look.pillar());
        }
        if (deep) for (int s = -1; s <= 1; s += 2) set(s, c - high, v, stair(look.stairs(), s < 0 ? Direction.WEST : Direction.EAST, false));
    }

    /** A step's block at the foot of something, never on the way through or in the place of anything else. */
    private void foot(int u, int y, int v, Direction toward) {
        if (!open(u, v) || way(u, v) || floor(u, v) != y - 1 || TrialHalls.climbs(room, u, v) >= 0) return;
        if (inClip(u, y, v) && level().getBlockState(at(u, y, v)).isAir()) set(u, y, v, stair(look.stairs(), toward, false));
    }

    /** A chandelier that stands: its chain up from the floor, stiff as a post, the lamp and its rod on top. */
    private void standingLamp(int u, int v) {
        int f = floor(u, v);
        if (f == TrialHalls.ROCK || way(u, v) || TrialHalls.climbs(room, u, v) >= 0) return;
        for (int i = 1; i <= 2; i++) set(u, f + i, v, chain());
        set(u, f + 3, v, lit(u, 0, v) ? lamp() : look.accent());
        if (lit(u, 0, v)) set(u, f + 4, v, b(Blocks.END_ROD).setValue(EndRodBlock.FACING, Direction.UP));
    }

    @Override
    protected void pilaster(int x, int z, int y0, int y1, Direction out) {
        if (!flipped()) {
            super.pilaster(x, z, y0, y1, out);
            return;
        }
        int top = Math.min(y1, roof(x, z) - 1);
        for (int y = y0; y < top; y++) set(x, y, z, pillar(x, y, z));
        set(x, top, z, slab(plinthSlab(), true));
        Direction side = out.getClockWise();
        foot(x + out.getStepX(), y0, z + out.getStepZ(), out.getOpposite());
        foot(x + side.getStepX(), y0, z + side.getStepZ(), side.getOpposite());
        foot(x - side.getStepX(), y0, z - side.getStepZ(), side);
    }

    /** How far the rock over a room swells where it lies bare: more over its middle, in soft lumps. */
    private int mound(int u, int v) {
        double a = Math.max(Math.abs(u) / (room.half() + 1.0), Math.abs(v - (room.len() - 1) / 2.0) / (room.len() / 2.0 + 0.5));
        return 1 + (int) Math.round((1 - a * a) * 2 + lumps(u, v, 4, 64));
    }

    /** The rock that tapers off under a room with nothing below it. */
    private void keel(int u, int v, int from) {
        double a = Math.hypot(u / (room.half() + SKIN + 0.5), (v - (room.len() - 1) / 2.0) / (room.len() / 2.0 + SKIN));
        int deep = (int) Math.round((1 - a) * 0.55 * Math.min(room.half() + 5, KEEL + 2) + lumps(u, v, 5, 65) * 4);
        for (int y = from; y > from - Math.min(deep, KEEL); y--) seal(u, y, v);
    }

    /** Smooth value noise in [0, 1) over the room's floor, {@code scale} blocks to a lump. */
    private double lumps(int u, int v, int scale, int salt) {
        double fx = u / (double) scale, fz = v / (double) scale;
        int ix = (int) Math.floor(fx), iz = (int) Math.floor(fz);
        double p = fx - ix, q = fz - iz;
        p = p * p * (3 - 2 * p);
        q = q * q * (3 - 2 * q);
        return (roll(ix, 0, iz, salt) * (1 - p) + roll(ix + 1, 0, iz, salt) * p) * (1 - q) + (roll(ix, 0, iz + 1, salt) * (1 - p) + roll(ix + 1, 0, iz + 1, salt) * p) * q;
    }

    /** The stair's floor at v, past its ends too. */
    private static int slope(int v) {
        return -Math.max(0, Math.min(TrialHalls.DEPTH, v));
    }

    /** The lowest floor of an open cell beside (u, v) (corners too), or ROCK. */
    private int beside(int u, int v) {
        int f = TrialHalls.ROCK;
        for (int du = -1; du <= 1; du++) for (int dv = -1; dv <= 1; dv++) f = Math.min(f, floor(u + du, v + dv));
        return f;
    }

    /** Rock here where there is none; never in a room. */
    void seal(int u, int y, int v) {
        if (inside(u, y, v) || solid(u, y, v)) return;
        set(u, y, v, rock(u, y, v));
    }

    private void solidify(int u, int y, int v, boolean laid) {
        if (laid) set(u, y, v, course(u, y, v, 0));
        else if (!solid(u, y, v)) set(u, y, v, rock(u, y, v));
    }

    /** The floor: the look's stone, worn in patches, an accent strip down the halls and a ring round a chamber's core. */
    BlockState tread(int u, int y, int v) {
        Chamber c = room.chamber();
        double wear = patch(u, 0, v, 26);
        if (room.kind() == Kind.WORK && purpose == HallsPurpose.SURVEY) return chart(u, v);
        if (c == Chamber.CAVERN) return wear < 0.35 ? look.floor() : wear < 0.6 ? b(ModEndStone.END_COBBLESTONE.get()) : END_STONE;
        if (c != null) {
            double d = Math.hypot(u, v - c.coreV());
            if (d < 1.5 || Math.abs(d - c.reach) < 0.5 || Math.abs(d - 3) < 0.5) return look.accent();
            for (int[] n : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int g = floor(u + n[0], v + n[1]);
                if (g != TrialHalls.ROCK && g < y) return look.accent(); // the lip of a step
            }
            if (flipped()) return Math.floorMod(v - c.coreV() - 3, 6) == 0 ? look.dado() : wall(u, y, v);
        } else if (flipped()) {
            return v % 3 == 0 ? look.dado() : wall(u, y, v); // beams, as every ceiling has
        } else if (room.kind() == Kind.JUNCTION ? Math.abs(u) + Math.abs(v - 4) == 3 : u == 0) return look.accent();
        if (wear < 0.16) return look.worn();
        return laid(u, v);
    }

    /** The look's floor, with the moss of its walls in patches on it where it has some. */
    private BlockState laid(int u, int v) {
        return look.mossy() && patch(u, 0, v, 28) > 0.7 ? look.dado() : look.floor();
    }

    /** The survey's floor: a cluster laid out in stone, the Eyrie in the middle, its satellites round it, a line to each. */
    private BlockState chart(int u, int v) {
        int w = v - 5, au = Math.abs(u), aw = Math.abs(w);
        if (au + aw <= 1) return b(Blocks.OBSIDIAN);
        if (au == 3 && aw == 2 || u == 0 && aw == 4) return b(Blocks.PURPUR_BLOCK);
        if (u == 0 && aw < 4 || au == 2 && aw == 1) return look.accent();
        return patch(u, 0, v, 26) < 0.16 ? look.worn() : laid(u, v);
    }

    int doorHigh() {
        return TrialHalls.DOOR_HIGH;
    }

    /** The way in through the shared wall: jambs and a lintel of the look's own stone. */
    private void archway() {
        boolean cave = room.chamber() == Chamber.CAVERN;
        int high = doorHigh();
        for (int u = -2; u <= 2; u++)
            for (int y = 0; y <= high + 1; y++) {
                boolean open = Math.abs(u) <= TrialHalls.DOOR_HALF && y > 0 && y <= high;
                if (open) set(u, y, -1, AIR);
                else if (y == 0) set(u, y, -1, look.accent());
                else if (!cave || roll(u, y, -1, 63) < 0.7) set(u, y, -1, y > high ? look.accent() : look.pillar());
            }
        for (int s = -1; s <= 1; s += 2) set(s, high, -1, stair(look.stairs(), s < 0 ? Direction.WEST : Direction.EAST, true));
    }

    // ---------------------------------------------------------------- the surface

    /** The court on the surface: a round of worn paving at the stair's head, an arch over the way down, and the gate home. */
    private void paveCourt() {
        for (int u = -COURT_R - 2; u <= COURT_R + 2; u++)
            for (int v = COURT - COURT_R - 2; v <= 6; v++) {
                double d = Math.hypot(u, v - COURT), edge = COURT_R + 0.4 + (roll(u, 0, v, 70) - 0.5);
                boolean lane = Math.abs(u) <= 3 && v > COURT && v < 0;
                boolean head = Math.abs(u) <= (room.kind() == Kind.WELL ? 5 : 3) && v >= 0 && v <= (room.kind() == Kind.WELL ? 7 : 5);
                if (d > edge && !lane && !head) continue;
                for (int y = 1; y <= 7; y++) set(u, y, v, AIR);
                if (head) {
                    if (!inside(u, -1, v)) {
                        foundation(u, -1, v, END_STONE, 13);
                        set(u, 0, v, look.accent());
                    }
                    continue;
                }
                foundation(u, -1, v, END_STONE, 12);
                double wear = patch(u, 0, v, 71);
                set(u, 0, v, lane || Math.abs(d - 3.2) < 0.5 ? look.accent() : wear < 0.2 ? look.worn() : wear < 0.32 || d > edge - 0.8 && wear < 0.6 ? b(ModEndStone.END_COBBLESTONE.get()) : laid(u, v));
            }
        // the arch over the head of the stair
        for (int s = -1; s <= 1; s += 2) {
            for (int y = 1; y <= 4; y++) set(3 * s, y, -1, look.pillar());
            set(2 * s, 5, -1, stair(look.stairs(), s < 0 ? Direction.EAST : Direction.WEST, false));
            set(3 * s, 5, -1, look.accent());
            set(2 * s, 4, -1, stair(look.stairs(), s < 0 ? Direction.WEST : Direction.EAST, true));
            set(3 * s, 6, -1, b(Blocks.END_ROD).setValue(EndRodBlock.FACING, Direction.UP));
        }
        for (int u = -1; u <= 1; u++) set(u, 5, -1, look.accent());
        set(0, 4, -1, b(Blocks.END_ROD).setValue(EndRodBlock.FACING, Direction.DOWN));
        // broken columns round the court, a lamp on those that stand
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * (0.12 + 0.152 * i) + Math.PI;
            int u = (int) Math.round(Math.cos(a) * 4.4), v = COURT + (int) Math.round(Math.sin(a) * 4.4), h = 1 + (int) (roll(i, 0, 0, 72) * 4);
            if (Math.abs(u) <= 1 && v < COURT) continue; // room round the gate
            for (int y = 1; y <= h; y++) set(u, y, v, look.pillar());
            set(u, h + 1, v, h >= 3 ? lamp() : slab(look.slab(), false));
        }
        // the gate home, as at every waystone; a free-standing dungeon has only its plinth and lights
        for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) set(u, 0, GATE + v, b(ModGround.POLISHED_VOID_SLATE.get()));
        if (pair != null) {
            set(0, 1, GATE, b(ModShelf.SMALL_SHELF_CRYSTAL_BUD.get()).setValue(AmethystClusterBlock.FACING, Direction.UP));
            RiftWaystonePiece.gate(this, 0, RiftWaystonePiece.GATE_DY, GATE, pair, 1, ref);
        }
        for (int s = -1; s <= 1; s += 2) set(s, 1, GATE - 1, b(ModTearPond.TEAL_FROGLIGHT.get()));
    }

    /** The straight stair: low walls where it is open to the sky, ribs over it further down. */
    private void flight() {
        for (int v = 0; v <= 4; v++) for (int s = -1; s <= 1; s += 2) {
            for (int y = -v; y <= 0; y++) set(2 * s, y, v, course(2 * s, y, v, y + v));
            set(2 * s, 1, v, v == 0 ? look.pillar() : roll(2 * s, 1, v, 73) < 0.8 ? slab(look.slab(), false) : AIR);
        }
        for (int v = 6; v < room.len(); v += 4) {
            int c = TrialHalls.ceiling(room, 0, v);
            for (int s = -1; s <= 1; s += 2) {
                set(s, c - 1, v, stair(look.stairs(), s < 0 ? Direction.WEST : Direction.EAST, true));
                sconceLamp(2 * s, floor(0, v) + 3, v, s * (v / 4 % 2 == 0 ? 1 : -1) > 0);
            }
        }
    }

    /** The winding stair: two wide round a pier, three steps a side and a landing in each corner. */
    private void well() {
        int deep = -TrialHalls.DEPTH;
        for (int u = -3 - SKIN; u <= 3 + SKIN; u++)
            for (int v = -SKIN; v <= 6 + SKIN; v++) {
                int w = v - 3, far = Math.max(Math.abs(u), Math.abs(w));
                if (!nearClip(u, v, 0)) continue;
                if (far <= 5) keel(u, v, deep - 2);
                if (far > 4) {
                    for (int y = deep - 2; y <= -1; y++) if (far == 5 || patch(u, y, v, 61) < 0.6) seal(u, y, v);
                    continue;
                }
                if (far == 4) {
                    for (int y = deep - 1; y <= 0; y++) if (!inside(u, y, v)) set(u, y, v, y == 0 || Math.floorMod(y, 5) == 0 ? look.accent() : course(u, y, v, y - deep));
                    // a broken kerb round its mouth, open to the court
                    if (v >= 0 && roll(u, 1, v, 74) < 0.75) set(u, 1, v, slab(look.slab(), false));
                    continue;
                }
                seal(u, deep - 1, v);
                set(u, deep, v, tread(u, deep, v));
                for (int y = deep + 1; y <= 7; y++) set(u, y, v, far <= 1 && y <= 1 ? far == 0 && Math.floorMod(y, 4) == 1 && y < 0 ? wall(u, y, v) : look.pillar() : AIR);
            }
        // the way round: near, right, far, left, and again
        int h = 0;
        for (int side = 0; h > deep || side == 0; side++) {
            int s = side % 4;
            for (int t = -1; t <= 1; t++) for (int o = 2; o <= 3; o++) {
                int[] c = ring(s, t, o);
                if (side == 0) landing(c, 0);
                else {
                    set(c[0], h - t - 1, c[1] + 3, stair(look.stairs(), Direction.from2DDataValue(new int[] {1, 2, 3, 0}[s]), false));
                    if (h - t - 2 > deep) set(c[0], h - t - 2, c[1] + 3, wall(c[0], h - t - 2, c[1]));
                }
            }
            if (side > 0) h -= 3;
            for (int a = 2; a <= 3; a++) for (int o = 2; o <= 3; o++) {
                int[] c = ring(s, a, o);
                if (h > deep) landing(c, h);
            }
        }
        // the landing at the stair's head reaches the near left corner too
        for (int a = 2; a <= 3; a++) for (int o = 2; o <= 3; o++) landing(ring(3, a, o), 0);
        // lights in the pier, one a turn on each side, and a bowl of light on its top
        for (int s = 0; s < 4; s++) for (int y = -2 - 3 * s; y > deep + 1; y -= 12) {
            int[] c = ring(s, 0, 1);
            if (lit(c[0], y, c[1])) set(c[0], y, c[1] + 3, lamp());
        }
        set(0, 2, 3, lamp());
        for (Direction d : Direction.Plane.HORIZONTAL) set(d.getStepX(), 2, 3 + d.getStepZ(), stair(look.stairs(), d.getOpposite(), false));
    }

    /** A cell of the well's ring, from its middle: along side {@code s} (near, right, far, left) at t, o out from the middle. */
    private static int[] ring(int s, int t, int o) {
        return switch (s) {
            case 0 -> new int[] {t, -o};
            case 1 -> new int[] {o, t};
            case 2 -> new int[] {-t, o};
            default -> new int[] {-o, -t};
        };
    }

    private void landing(int[] c, int y) {
        set(c[0], y, c[1] + 3, look.accent());
        set(c[0], y - 1, c[1] + 3, wall(c[0], y - 1, c[1]));
    }

    // ---------------------------------------------------------------- halls

    BlockState lamp() {
        return look.lamp();
    }

    /** A lamp set in a wall, if this one burns. */
    void sconceLamp(int u, int y, int v, boolean here) {
        if (here && (lit(u, y, v) || lasting(v))) set(u, y, v, lamp());
    }

    /** A lamp that has outlasted the rest: with none left a hall is black under the darker shader packs. */
    private boolean lasting(int v) {
        return switch (room.kind()) {
            case HALLWAY, STEPS -> v == 3;
            case GALLERY -> v == 5;
            case WORK -> v == 2;
            default -> false;
        };
    }

    /** A lamp on a chain from the ceiling, its rod hanging {@code drop} under it. */
    void hangLamp(int u, int v, int drop) {
        int c = roof(u, v);
        if (flipped()) {
            // a lamp post on the ceiling's paving, and here and there a chandelier under it
            boolean burns = lit(u, 0, v) || lasting(v);
            for (int i = 1; i < drop; i++) set(u, c - i, v, b(look.fence()));
            if (burns) set(u, c - drop, v, lamp());
            else if (drop == 1) set(u, c - 1, v, slab(look.slab(), true));
            if (room.chamber() != null && Math.hypot(u, v - room.chamber().coreV()) > 4.5) standingLamp(u, v);
            return;
        }
        if (!lit(u, 0, v) && !lasting(v)) {
            if (roll(u, 0, v, 75) < 0.5) for (int i = 1; i < drop; i++) set(u, c - i, v, chain());
            return;
        }
        for (int i = 1; i < drop; i++) set(u, c - i, v, chain());
        set(u, c - drop, v, lamp());
        set(u, c - drop - 1, v, b(Blocks.END_ROD).setValue(EndRodBlock.FACING, Direction.DOWN));
    }

    private void hall() {
        int len = room.len();
        for (int v = 0; v < len; v += 3) {
            int f = floor(0, v), c = TrialHalls.ceiling(room, 0, v);
            for (int s = -1; s <= 1; s += 2) {
                if (!flipped()) set(s, c - 1, v, stair(look.stairs(), s < 0 ? Direction.WEST : Direction.EAST, true));
                else if (v > 0 && v < len - 1) set(s, f + 1, v, stair(look.stairs(), s < 0 ? Direction.WEST : Direction.EAST, false));
                sconceLamp(2 * s, f + 3, v, (v / 3 + room.salt() & 1) == (s > 0 ? 1 : 0));
            }
        }
        if (room.kind() == Kind.HALLWAY) HallsPassage.line(this);
        grow(0.12);
    }

    /** Where the work was done: bays of it down both sides, a lamp over the middle between ribs. */
    private void work() {
        int top = room.high();
        for (int s = -1; s <= 1; s += 2) for (int v : new int[] {0, 10}) pilaster(4 * s, v, 1, top, s < 0 ? Direction.EAST : Direction.WEST);
        for (int v = 2; v <= 8; v += 6) hangLamp(0, v, 2);
        HallsWork.stand(this);
        // where the tower broke through the roof, on a side nothing opens from
        if (purpose == HallsPurpose.FOOTING) for (int s = -1; s <= 1; s += 2)
            if (!room.exits().contains(new TrialHalls.Exit(5 * s, 5, 0, s > 0 ? 3 : 1))) caveIn(3 * s, 5, 0, top + 1, 1);
        grow(0.08);
    }

    private void gallery() {
        int top = room.high();
        for (int v : new int[] {1, 9}) for (int s = -1; s <= 1; s += 2) pilaster(2 * s, v, 1, top, s < 0 ? Direction.EAST : Direction.WEST);
        for (int v = 2; v <= 8; v += 3) hangLamp(0, v, v == 5 ? 1 : 2);
        for (int s = -1; s <= 1; s += 2) {
            if (roll(s, 0, 3, 76) < 0.5) urn(2 * s, 1, 2);
            // a picture in the wall where no way leads out of its middle
            if (!busy(3 * s, 5))
                relief(3 * s, 5, s < 0 ? 2 : 8, s < 0 ? Direction.WEST : Direction.EAST, room.salt() + s, 5);
        }
        grow(0.12);
    }

    /** Whether anything open lies behind this side wall's middle. */
    boolean busy(int u, int v) {
        for (int d = -3; d <= 3; d++) for (int y = 1; y <= 5; y++) if (inside(u, y, v + d)) return true;
        return false;
    }

    private void junction() {
        int top = room.high();
        for (int su = -1; su <= 1; su += 2) for (int v : new int[] {1, 7}) {
            int u = 3 * su;
            for (int y = 1; y <= top; y++) set(u, y, v, y == 3 && lit(u, y, v) ? lamp() : pillar(u, y, v));
            for (Direction d : Direction.Plane.HORIZONTAL)
                if (flipped()) foot(u + d.getStepX(), 1, v + d.getStepZ(), d.getOpposite());
                else set(u + d.getStepX(), top, v + d.getStepZ(), stair(look.stairs(), d.getOpposite(), true));
        }
        if (!flipped()) corbels(-4, 0, 4, 8, top);
        else for (int i = 0; i <= 8; i++) for (int s = -1; s <= 1; s += 2) {
            foot(4 * s, 1, i, s < 0 ? Direction.WEST : Direction.EAST);
            foot(i - 4, 1, 4 + 4 * s, s < 0 ? Direction.NORTH : Direction.SOUTH);
        }
        hangLamp(0, 4, 2);
        // the ways that lead nowhere now: walled up long ago
        for (TrialHalls.Exit x : TrialHalls.ways(room)) {
            if (room.exits().contains(x)) continue;
            Direction out = Direction.from2DDataValue(x.turn()), side = out.getClockWise();
            for (int k = -2; k <= 2; k++) for (int y = 1; y <= 5; y++) {
                int u = x.u() + side.getStepX() * k, v = x.v() + side.getStepZ() * k;
                if (inside(u, y, v)) continue;
                set(u, y, v, Math.abs(k) == 2 ? look.pillar() : y == 5 ? look.accent() : roll(u, y, v, 77) < 0.5 ? b(ModEndStone.CRACKED_END_STONE_BRICKS.get()) : b(ModEndStone.END_COBBLESTONE.get()));
            }
        }
        grow(0.2);
    }

    // ---------------------------------------------------------------- side rooms

    /** Where the room's Cracked Vault stands, in its frame; null for a room that has none. */
    int[] lesser() {
        return switch (room.kind()) {
            case SHRINE -> new int[] {0, 2, 7};
            case STORE -> new int[] {2, 1, 5};
            case CELLS -> new int[] {3, 1, 7};
            case ROOST -> new int[] {0, 1, 7};
            default -> null;
        };
    }

    void lesserVault(Direction face) {
        int[] p = lesser();
        set(p[0], p[1], p[2], ModEnchanting.CRACKED_VAULT.get().defaultBlockState().setValue(CrackedVaultBlock.FACING, face));
        if (inClip(p[0], p[1], p[2]) && level().getBlockEntity(at(p[0], p[1], p[2])) instanceof CrackedVaultBlockEntity v) v.setLoot(VAULT_LOOT);
    }

    /** Now and then a Shellward beside the vault, where the makers used them, shut until somebody comes close; it faces (du, dv) of the room. */
    private void ward(int u, int v, int du, int dv) {
        if (!purpose.minded() || !inClip(u, 1, v) || roll(u, 1, v, 142) >= DungeonConfig.storeWard()) return;
        BlockPos p = at(u, 1, v), to = at(u + du, 1, v + dv);
        set(u, 1, v, AIR);
        Shellward.place(level(), p, Direction.getNearest(to.getX() - p.getX(), 0, to.getZ() - p.getZ()));
    }

    private void shrine() {
        for (int u = -2; u <= 2; u++) set(u, 1, 7, look.accent());
        for (int u = -1; u <= 1; u++) set(u, 1, 6, stair(look.stairs(), Direction.SOUTH, false));
        for (int s = -1; s <= 1; s += 2) {
            pilaster(2 * s, 2, 1, room.high(), s < 0 ? Direction.EAST : Direction.WEST);
            candles(2 * s, 2, 7, 80 + s);
            candles(2 * s, 1, 6, 82 + s);
            sconceLamp(3 * s, 3, 4, true);
        }
        set(room.salt() % 2 == 0 ? 3 : -3, 3, 4, lamp()); // a prize is never in the dark
        mural(1, 5, 8, Direction.SOUTH, Math.floorMod(room.salt(), 5), 3, 2);
        lesserVault(Direction.NORTH);
        grow(0.1);
    }

    private void store() {
        for (int v = 1; v <= 5; v++) {
            // shelves down one side, two boards high
            if (roll(-3, 0, v, 78) < 0.8) set(-3, 1, v, slab(look.slab(), true));
            if (roll(-3, 0, v, 79) < 0.8) set(-3, 3, v, slab(look.slab(), true));
            if (roll(-3, 0, v, 78) < 0.8 && roll(-3, 0, v, 80) < 0.3) candles(-3, 2, v, 85);
        }
        for (int[] c : new int[][] {{3, 1}, {3, 3}, {0, 5}, {-1, 5}, {3, 4}}) if (roll(c[0], 1, c[1], 81) < 0.55) urn(c[0], 1, c[1]);
        set(4, 3, 3, lamp()); // a prize is never in the dark
        hangLamp(0, 3, 1);
        lesserVault(Direction.NORTH);
        ward(1, 5, 0, -1);
        cobwebs(-3, 0, 3, 5, room.high(), 0.08);
    }

    /** A basin of tears, lit from under: a place to drink, not a prize. */
    private void pool() {
        for (int u = -2; u <= 2; u++) for (int v = 2; v <= 6; v++) {
            boolean in = Math.abs(u) <= 1 && v >= 3 && v <= 5;
            set(u, in ? -1 : 0, v, in ? u == 0 && v == 4 ? b(ModTearPond.TEAL_FROGLIGHT.get()) : look.accent() : look.accent());
            if (in) set(u, 0, v, b(ModFluids.VOID_TEARS_BLOCK.get()));
        }
        for (int s = -1; s <= 1; s += 2) {
            pilaster(3 * s, 1, 1, room.high(), s < 0 ? Direction.EAST : Direction.WEST);
            pilaster(3 * s, 7, 1, room.high(), s < 0 ? Direction.EAST : Direction.WEST);
        }
        if (roll(0, 0, 7, 83) < 0.6) urn(0, 1, 7);
        relief(3, 5, 8, Direction.SOUTH, room.salt(), 4);
        grow(0.25);
    }

    /** A row of cells down either side; one bar-gate has been bent open, and what it held was left. */
    private void cells() {
        BlockState bars = b(Blocks.IRON_BARS).setValue(IronBarsBlock.NORTH, true).setValue(IronBarsBlock.SOUTH, true);
        for (int s = -1; s <= 1; s += 2) {
            for (int v = 1; v <= 8; v++) {
                boolean post = v == 1 || v == 5;
                boolean gone = s > 0 ? v >= 6 : v == 3 && roll(0, 0, 3, 84) < 0.6 || v == 7 && roll(0, 0, 7, 84) < 0.6;
                for (int y = 1; y <= 4; y++) {
                    if (post) for (int u = 2; u <= 3; u++) set(u * s, y, v, y == 4 ? look.accent() : wall(u * s, y, v));
                    else if (y == 4) set(2 * s, y, v, look.accent());
                    else if (!gone || y == 3 && roll(s, y, v, 86) < 0.5) set(2 * s, y, v, bars);
                }
            }
            for (int v : new int[] {3, 7}) if (roll(s, 0, v, 87) < 0.6) set(3 * s, 4, v, chain());
        }
        if (roll(-3, 0, 8, 88) < 0.7) urn(-3, 1, 8);
        for (int v = 1; v <= 5; v += 4) sconceLamp(2, 3, v, true);
        hangLamp(0, 8, 1);
        set(4, 3, 7, lamp()); // a prize is never in the dark
        lesserVault(Direction.WEST);
        ward(3, 8, -1, 0);
    }

    /** A hall that came down: a heap to its roof, and an urn someone set by it. */
    private void fallen() {
        for (int u = -1; u <= 1; u++) for (int v = 2; v < room.len(); v++) {
            int h = (int) Math.round((v - 1.5) * 1.1 + roll(u, 0, v, 89) * 1.2);
            for (int y = 1; y <= Math.min(room.high(), h); y++) set(u, y, v, debris(u, y, v));
        }
        urn(roll(0, 0, 0, 90) < 0.5 ? -1 : 1, 1, 1);
        cobwebs(-1, 0, 1, 3, room.high(), 0.15);
    }

    void urn(int x, int y, int z) {
        if (!inClip(x, y, z)) return;
        set(x, y, z, b(ModEndStone.FIRST_URN.get()));
        BlockPos p = at(x, y, z);
        net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level(), RandomSource.create(seed ^ p.asLong()), p, POT_LOOT);
    }

    /** What grows here: along the foot of the walls and down from the ceiling, never on the way through. */
    void grow(double chance) {
        for (int u = -room.half(); u <= room.half(); u++)
            for (int v = 0; v < room.len(); v++) {
                int f = floor(u, v);
                if (f == TrialHalls.ROCK || TrialHalls.climbs(room, u, v) >= 0 || !nearClip(u, v, 0)) continue;
                boolean edge = edge(u, v);
                int c = roof(u, v);
                BlockState sprout = look.sprout(roll(u, 1, v, 92)), hang = look.hang(roll(u, 2, v, 92));
                if (sprout != null && edge && !way(u, v) && roll(u, 1, v, 91) < chance * 2 && empty(u, f + 1, v)) set(u, f + 1, v, sprout);
                if (hang != null && c - f > 5 && patch(u, 9, v, 93) < chance * 1.5 && roll(u, 2, v, 94) < 0.5 && empty(u, c - 1, v) && solid(u, c, v) && level().getBlockState(at(u, c, v)).isFaceSturdy(level(), at(u, c, v), Direction.DOWN)) {
                    set(u, c - 1, v, hang);
                    if (hang.is(Blocks.CHAIN)) for (int i = 2; i <= 1 + (int) (roll(u, 3, v, 95) * Math.min(3, c - f - 5)); i++) set(u, c - i, v, hang);
                }
            }
    }

    boolean empty(int u, int y, int v) {
        return inClip(u, y, v) && level().getBlockState(at(u, y, v)).isAir() && solid(u, y - 1, v) | solid(u, y + 1, v);
    }

    // ---------------------------------------------------------------- the chambers

    void column(int u, int v, boolean lamps) {
        int f = floor(u, v), c = TrialHalls.ceiling(room, u, v);
        if (f == TrialHalls.ROCK || !nearClip(u, v, 2)) return;
        set(u, f, v, look.accent());
        for (int y = f + 1; y < c; y++) set(u, y, v, lamps && y == f + 4 && lit(u, y, v) ? lamp() : pillar(u, y, v));
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int x = u + d.getStepX(), z = v + d.getStepZ();
            if (flipped()) foot(x, f + 1, z, d.getOpposite());
            else if (open(x, z) && TrialHalls.ceiling(room, x, z) >= c) set(x, c - 1, z, stair(look.stairs(), d.getOpposite(), true));
        }
    }

    /** A pillar that broke: its stump, and what fell from it. */
    void stump(int u, int v) {
        int f = floor(u, v), h = 1 + (int) (roll(u, 0, v, 96) * 3);
        for (int y = f + 1; y <= f + h; y++) set(u, y, v, pillar(u, y, v));
        set(u, f + h + 1, v, slab(look.slab(), false));
    }

    void columnOrStump(int u, int v) {
        if (roll(u, 0, v, 97) < DungeonConfig.arenaBrokenPillars() * 0.7) stump(u, v);
        else column(u, v, true);
    }

    /** A parapet's block on a ledge, gaps worn in it. */
    void parapet(int u, int v) {
        if (way(u, v) || roll(u, 0, v, 98) > 0.7) return;
        set(u, floor(u, v) + 1, v, roll(u, 0, v, 99) < 0.75 ? b(look.fence()) : slab(look.slab(), false));
    }

    private void furnish() {
        Chamber c = room.chamber();
        int m = c.coreV(), half = c.half;
        switch (c) {
            case PIT -> {
                for (int u = -10; u <= 10; u++) for (int w = -10; w <= 10; w++)
                    if (Math.max(Math.abs(u), Math.abs(w)) == 10 && Math.min(Math.abs(u), Math.abs(w)) > 1) parapet(u, m + w);
                for (int s = -1; s <= 1; s += 2) for (int w : new int[] {-10, -5, 5, 10}) {
                    pilaster(half * s, m + w, 1, c.high, s < 0 ? Direction.EAST : Direction.WEST);
                    sconceLamp((half + 1) * s, 4, m + w + (w < 0 ? 2 : -2), true);
                }
                for (int su = -1; su <= 1; su += 2) for (int sw = -1; sw <= 1; sw += 2) hangLamp(5 * su, m + 5 * sw, 2);
                // lights sunk in the pit's corners
                for (int su = -1; su <= 1; su += 2) for (int sw = -1; sw <= 1; sw += 2) if (lit(9 * su, -3, 9 * sw)) set(9 * su, -3, m + 9 * sw, lamp());
            }
            case PLATFORM -> {
                for (int su = -1; su <= 1; su += 2) for (int sw = -1; sw <= 1; sw += 2) {
                    column(7 * su, m + 7 * sw, true);
                    hangLamp(3 * su, m + 3 * sw, 3);
                    set(4 * su, 3, m + 4 * sw, flipped() ? chain() : b(look.fence()));
                    set(4 * su, 4, m + 4 * sw, b(Blocks.END_ROD).setValue(EndRodBlock.FACING, Direction.UP));
                    for (int v = 4; v <= 18; v += 7) sconceLamp((half + 1) * su, 2, v, true);
                }
                for (int s = -1; s <= 1; s += 2) for (int u = -7; u <= 7; u++) if (Math.abs(u) > 1) parapet(u, m + 9 * s);
            }
            case NAVE -> {
                for (int v = 2; v <= 24; v += 4) for (int s = -1; s <= 1; s += 2) {
                    if (Math.abs(v - m) <= 1) continue; // the ways out through the aisles
                    if (v > 2 && v < 20 && roll(s, 0, v, 97) < DungeonConfig.arenaBrokenPillars() * 0.5) stump(5 * s, v);
                    else column(5 * s, v, true);
                    sconceLamp((half + 1) * s, 3, v + 2, v + 2 != m && v < 22);
                }
                for (int v = 5; v <= 21; v += 8) hangLamp(0, v, 3);
                relief(3, 7, c.len, Direction.SOUTH, room.salt(), 5);
            }
            case ROTUNDA -> {
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI / 8 + i * Math.PI / 4;
                    int u = (int) Math.round(Math.cos(a) * 11), w = (int) Math.round(Math.sin(a) * 11);
                    if (open(u, m + w) && !way(u, m + w)) columnOrStump(u, m + w);
                }
                hangLamp(0, m, 4);
                for (int i = 0; i < 4; i++) {
                    int[] t = TrialHalls.turn(i, 6, 0);
                    hangLamp(t[0], m + t[1], 3);
                    int[] q = TrialHalls.turn(i, 6, 6);
                    if (lit(q[0], 0, q[1])) set(q[0], floor(q[0], m + q[1]), m + q[1], lamp());
                }
            }
            case CROSSING -> {
                for (int su = -1; su <= 1; su += 2) for (int sw = -1; sw <= 1; sw += 2) {
                    columnOrStump(6 * su, m + 6 * sw);
                    // each arm's mouth stands between half pillars
                    pilaster(4 * su, m + 10 * sw, 1, c.high, su < 0 ? Direction.EAST : Direction.WEST);
                    sconceLamp(5 * su, 3, m + 11 * sw, true);
                    sconceLamp(11 * su, 3, m + 5 * sw, true);
                }
                for (int i = 0; i < 4; i++) {
                    int[] t = TrialHalls.turn(i, 7, 0);
                    hangLamp(t[0], m + t[1], 2);
                }
            }
            case TERRACE -> {
                for (int w = -11; w <= 11; w++) if (Math.abs(w) > 7 || Math.abs(w) < 5) parapet(5, m + w);
                for (int w : new int[] {-8, -3, 3, 8}) column(9, m + w, true);
                for (int w : new int[] {-7, 7}) columnOrStump(-7, m + w);
                for (int w = -9; w <= 9; w += 6) sconceLamp(-half - 1, 3, m + w, true);
                hangLamp(-3, m - 5, 3);
                hangLamp(-3, m + 5, 3);
                for (int w = -2; w <= 2; w += 4) if (lit(4, 2, w)) set(5, 1, m + w, lamp()); // lamps in the terrace's face
            }
            case CAVERN -> {
                // two of the old hall's corners still stand
                for (int s = -1; s <= 1; s += 2) for (int w : new int[] {-7, 7}) if (open(7 * s, m + w) && roll(s, 0, w, 100) < 0.7) stump(7 * s, m + w);
                for (int i = 0; i < 26; i++) {
                    int u = (int) (roll(i, 0, 1, 101) * 23) - 11, v = 1 + (int) (roll(i, 0, 2, 101) * 23);
                    if (!open(u, v) || way(u, v) || Math.hypot(u, v - m) < 4) continue;
                    int f = floor(u, v), top = TrialHalls.ceiling(room, u, v);
                    if (i % 3 == 0) for (int k = 1; k <= 1 + (int) (roll(i, 1, 3, 101) * 3) && top - k > f + 4; k++) set(u, top - k, v, END_STONE);
                    else if (Math.hypot(u, v - m) > 6 && f <= 0) set(u, f + 1, v, i % 3 == 1 ? loose() : slab(ModEndStone.END_COBBLESTONE_SLAB.get(), false));
                }
                for (int i = 0; i < 6; i++) {
                    int[] t = TrialHalls.turn(i, i < 4 ? 8 : 5, i < 4 ? 5 : 0);
                    if (open(t[0], m + t[1]) && lit(t[0], 0, t[1])) set(t[0], floor(t[0], m + t[1]), m + t[1], lamp());
                }
            }
            default -> moreFurnish(m);
        }
        if (c != Chamber.ROTUNDA && c != Chamber.CAVERN && c != Chamber.HALL) ribs(m);
        if (flipped()) {
            doorAbove(-1, 1);
            doorAbove(room.len(), -1);
        }
        HallsWork.stand(this);
        grow(0.16);
        // the way in stays clear whatever was set beside it
        for (int u = -1; u <= 1; u++) for (int y = 1; y <= 4; y++) set(u, y, 0, AIR);
        core(c, m);
        vaultStand(c);
    }

    /** Beams across a chamber's ceiling, each on a pilaster at either wall. */
    private void ribs(int m) {
        for (int w = -9; w <= 9; w += 6) {
            int v = m + w;
            for (int u = -room.half(); u <= room.half(); u++) {
                if (!open(u, v)) continue;
                int y = TrialHalls.ceiling(room, u, v) - 1;
                if (!flipped() && inClip(u, y, v) && level().getBlockState(at(u, y, v)).isAir()) set(u, y, v, look.dado());
                boolean end = !open(u - 1, v) || !open(u + 1, v);
                if (!end || room.chamber() == Chamber.PIT) continue;
                int in = open(u + 1, v) ? 1 : -1;
                if (flipped()) {
                    int f = floor(u, v), t = roof(u, v);
                    for (int k = f + 1; k < t; k++) set(u, k, v, k == t - 1 ? look.accent() : look.pillar());
                    foot(u + in, f + 1, v, in > 0 ? Direction.WEST : Direction.EAST);
                    continue;
                }
                for (int k = floor(u, v) + 1; k < y; k++) set(u, k, v, k == floor(u, v) + 1 ? look.accent() : look.pillar());
                if (open(u + in, v)) set(u + in, y - 1, v, stair(look.stairs(), in > 0 ? Direction.WEST : Direction.EAST, true));
            }
        }
    }

    private void core(Chamber c, int m) {
        int f = TrialHalls.coreFloor(c);
        boolean late = !purpose.theirs();
        for (int u = -1; u <= 1; u++) for (int w = -1; w <= 1; w++) set(u, f, m + w, !late ? look.accent() : u != 0 && w != 0 ? b(Blocks.END_STONE_BRICKS) : b(Blocks.OBSIDIAN));
        // the Overworld's builders came long after this hall was laid: they broke its floor open to set their Core down
        if (late) for (int u = -2; u <= 2; u++) for (int w = -2; w <= 2; w++)
            if (Math.max(Math.abs(u), Math.abs(w)) == 2 && floor(u, m + w) == f && roll(u, 0, m + w, 121) < 0.55) set(u, f, m + w, b(ModEndStone.END_COBBLESTONE.get()));
        set(0, f + 1, m, ModDungeons.TRIAL_CORE.get().defaultBlockState());
        if (inClip(0, f + 1, m) && level().getBlockEntity(core()) instanceof TrialCoreBlockEntity core) {
            core.setReach(c.reach);
            core.setVault(vault());
            tell(core);
        }
    }

    /** Tells a new core whose themes it runs and what it pays. */
    void tell(TrialCoreBlockEntity core) {
        core.setGround(style.ground());
        if (!keys && pair != null) core.setSecond();
        else if (!keys) core.setWild();
    }

    /** The Trial Vault on the far side, between two lights, an urn or two by it. */
    private void vaultStand(Chamber c) {
        int f = TrialHalls.vaultFloor(c), v = c.vaultV();
        for (int u = -2; u <= 2; u++) for (int z = v - 1; z <= v + 1; z++) if (open(u, z)) for (int y = f + 1; y <= f + 3; y++) set(u, y, z, AIR);
        set(0, f, v, look.accent());
        set(0, f + 1, v, ModDungeons.TRIAL_VAULT.get().defaultBlockState().setValue(TrialVaultBlock.FACING, Direction.NORTH));
        for (int s = -1; s <= 1; s += 2) {
            set(s, f + 1, v + 1, look.pillar());
            set(s, f + 2, v + 1, b(Blocks.END_ROD).setValue(EndRodBlock.FACING, Direction.UP));
            if (open(2 * s, v + 1) && roll(s, 0, v, 102) < 0.7) urn(2 * s, f + 1, v + 1);
        }
    }
}
