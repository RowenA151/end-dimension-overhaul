package io.github.rowena151.endoverhaul.city;

import io.github.rowena151.endoverhaul.config.CityRoomsConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.gravity.UpfallClusterBlock;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModGravity;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * The beams in one tower of an End City (docs/10): a thin one up the middle of its shaft from the room it stands on to its top room, with a
 * landing wherever there is a floor or a door to step off at ({@link io.github.rowena151.endoverhaul.gravity.Shaft}), and on
 * the altar's tower a second one from the top room out onto the roof. They stand where the ladders were.
 *
 * <p>Laid out last, from the city's pieces alone. Of every cell it changes it keeps what belongs there with the beam and what
 * without it, so a beam that dies later with its domain leaves the ladders a Decaying City is built with. In a Decaying City
 * only a tower that is whole can have a live one, and half of those have died too ({@code cityRooms.beamsDead}).
 */
public class CityBeamPiece extends StructurePiece implements CityPiece {
    /** What a cell holds. A ladder is one of the last four, by the way it faces (its 2D data value). */
    private enum What {
        AIR, FLOOR, LEDGE, STEP, HEART, BEAM, ALTAR, LADDER_S, LADDER_W, LADDER_N, LADDER_E;

        static What ladder(Direction facing) {
            return values()[LADDER_S.ordinal() + facing.get2DDataValue()];
        }
    }

    /** A cell with the beam alive, and with it dead. */
    private record Cell(What live, What dead) {}

    /** The seed's roll for whether a ruin's beam died. */
    private static final int DEAD = 163, WEAR = 164;

    private final Map<BlockPos, Cell> cells;
    private final BlockPos foot;
    @Nullable
    private final BlockPos altarFoot;
    /** Lengths in {@link UpfallClusterBlock#SPAN_STEP}s. */
    private final int span, altarSpan;
    private final boolean sound;
    private final CityState state;

    private CityBeamPiece(Map<BlockPos, Cell> cells, BlockPos foot, int span, @Nullable BlockPos altarFoot, int altarSpan, boolean sound, CityState state) {
        super(ModCities.BEAM_PIECE.get(), 0, BoundingBox.encapsulatingPositions(cells.keySet()).orElseThrow());
        this.cells = cells;
        this.foot = foot;
        this.span = span;
        this.altarFoot = altarFoot;
        this.altarSpan = altarSpan;
        this.sound = sound;
        this.state = state;
    }

    public CityBeamPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModCities.BEAM_PIECE.get(), tag);
        cells = new LinkedHashMap<>();
        long[] at = tag.getLongArray("at");
        byte[] live = tag.getByteArray("live"), dead = tag.getByteArray("dead");
        for (int i = 0; i < Math.min(at.length, Math.min(live.length, dead.length)); i++) cells.put(BlockPos.of(at[i]), new Cell(What.values()[live[i]], What.values()[dead[i]]));
        foot = BlockPos.of(tag.getLong("foot"));
        span = tag.getInt("span");
        altarFoot = tag.contains("altar") ? BlockPos.of(tag.getLong("altar")) : null;
        altarSpan = tag.getInt("altarSpan");
        sound = tag.getBoolean("sound");
        CityState s = EndCities.read(tag);
        state = s == null ? CityState.DOMAIN : s;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        byte[] live = new byte[cells.size()], dead = new byte[cells.size()];
        long[] at = new long[cells.size()];
        int i = 0;
        for (var e : cells.entrySet()) {
            at[i] = e.getKey().asLong();
            live[i] = (byte) e.getValue().live.ordinal();
            dead[i++] = (byte) e.getValue().dead.ordinal();
        }
        tag.putLongArray("at", at);
        tag.putByteArray("live", live);
        tag.putByteArray("dead", dead);
        tag.putLong("foot", foot.asLong());
        tag.putInt("span", span);
        if (altarFoot != null) tag.putLong("altar", altarFoot.asLong());
        tag.putInt("altarSpan", altarSpan);
        tag.putBoolean("sound", sound);
        EndCities.write(tag, state);
    }

    @Override
    public CityState endoverhaul$cityState() {
        return state;
    }

    @Override
    public void endoverhaul$setCityState(CityState s) {}

    @Override
    public boolean endoverhaul$holdsAltar() {
        return false;
    }

    @Override
    public boolean endoverhaul$sound() {
        return sound;
    }

    /** The crystal in the room the tower stands on. */
    public BlockPos foot() {
        return foot;
    }

    /** The crystal in the top room whose beam goes out on the roof, by the altar; null: this tower holds none. */
    @Nullable
    public BlockPos altarFoot() {
        return altarFoot;
    }

    public int reach() {
        return span * UpfallClusterBlock.SPAN_STEP;
    }

    // ---------------------------------------------------------------- laying out

    /** Adds the beams of a city just laid out. {@link CityTops#choose} has picked the altar's tower. */
    public static void plan(List<StructurePiece> pieces, CityState state, long seed, Consumer<StructurePiece> add) {
        for (StructurePiece p : pieces) {
            if (!CityTops.name(p).equals("tower_base")) continue;
            CityBeamPiece beam = of(pieces, p, state);
            if (beam == null || state == CityState.DECAYING && !beam.lives(seed)) continue;
            add.accept(beam);
        }
    }

    /** The crystals of every live beam a city laid out as {@code pieces} has. For checks and tours. */
    public static List<BlockPos> crystals(List<StructurePiece> pieces) {
        List<BlockPos> out = new ArrayList<>();
        for (StructurePiece p : pieces) {
            if (!(p instanceof CityBeamPiece b)) continue;
            out.add(b.foot);
            if (b.altarFoot != null) out.add(b.altarFoot);
        }
        return out;
    }

    /** Whether the beam still runs in a city that decays. */
    private boolean lives(long seed) {
        return sound && CityState.roll(seed, foot.getX(), foot.getY(), foot.getZ(), DEAD) >= CityRoomsConfig.beamsDead();
    }

    @Nullable
    private static CityBeamPiece of(List<StructurePiece> pieces, StructurePiece base, CityState state) {
        Map<BlockPos, Cell> cells = new LinkedHashMap<>();
        StructurePiece top = null, holds = null;
        // over one of the city's high rooms the shaft goes on down through its upper half
        int low = ((CityPiece) base).endoverhaul$builtOn() instanceof CityPiece roof && roof.endoverhaul$builtOn() instanceof CityRoomPiece room && room.room() != CityRoomPiece.Room.HALL ? 4 : 0;
        for (StructurePiece p = base; p != null; p = next(pieces, p)) {
            String name = CityTops.name(p);
            Drawing d = new Drawing(cells, p);
            What rungs = ladder(p, Direction.NORTH);
            switch (name) {
                case "tower_base" -> {
                    d.set(3, -low - 1, 3, What.HEART, What.FLOOR);
                    d.set(3, -low, 3, What.BEAM, What.AIR);
                    for (int y = 1 - low; y <= 2; y++) d.set(3, y, 3, What.AIR, What.AIR);
                    for (int y = -low; y <= 3; y++) d.set(3, y, 4, What.AIR, ladder(p, Direction.NORTH));
                }
                case "tower_piece" -> {
                    // a floor to step off at where a bridge or a lamp room has its door
                    if (hasBridge(pieces, p)) d.ring(3, 0, 3, What.FLOOR, (x, z) -> x == 2 && z == 3 ? What.STEP : What.AIR);
                }
                case "tower_top" -> d.ring(4, 0, 4, What.FLOOR, (x, z) -> x == 3 && z <= 4 ? What.STEP : What.AIR);
                case "fat_tower_base" -> {
                    d.ring(6, 0, 6, What.FLOOR, (x, z) -> x == 6 && z == 7 ? rungs : What.AIR);
                    for (int y = -2; y < 0; y++) d.set(6, y, 7, What.AIR, ladder(p, Direction.NORTH));
                    for (int y = 1; y <= 3; y++) d.set(3, y, 3, What.AIR, ladder(p, Direction.EAST));
                }
                case "fat_tower_middle" -> {
                    d.ring(6, 0, 6, What.LEDGE, (x, z) -> What.AIR);
                    for (int i = 3; i <= 4; i++) { // four ways over to the gallery
                        d.set(i, 0, 6, What.LEDGE, What.AIR);
                        d.set(12 - i, 0, 6, What.LEDGE, What.AIR);
                        d.set(6, 0, i, What.LEDGE, What.AIR);
                        d.set(6, 0, 12 - i, What.LEDGE, What.AIR);
                    }
                    d.set(3, 0, 3, What.LEDGE, ladder(p, Direction.EAST));
                    for (int y = 1; y <= 7; y++) d.set(3, y, 3, What.AIR, ladder(p, Direction.EAST));
                }
                case "fat_tower_top" -> {
                    // two corners of the ring are floor already, with pillars on them
                    d.ring(8, 0, 8, What.FLOOR, (x, z) -> x == 9 && z == 7 || x == 7 && z == 9 ? What.FLOOR : What.AIR);
                    d.set(5, 0, 5, What.FLOOR, ladder(p, Direction.EAST));
                }
                case "hall" -> {
                    d.set(CityHall.COLUMN.getX(), 0, CityHall.COLUMN.getZ(), What.AIR, What.FLOOR);
                    d.set(CityHall.COLUMN.getX(), 1, CityHall.COLUMN.getZ(), What.AIR, What.AIR);
                    int quarter = ((CityRoomPiece) p).quarter();
                    d.set(CityHall.fromBelow(quarter).getX(), 0, CityHall.fromBelow(quarter).getZ(), What.FLOOR, ladder(p, CityHall.facing(quarter)));
                }
                default -> {}
            }
            CityTops.Roof roof = CityTops.roof(name);
            if (roof == null) continue;
            top = p;
            if (!((CityPiece) p).endoverhaul$holdsAltar()) continue;
            holds = p;
            BlockPos rung = roof.ladder();
            d.set(rung.getX(), rung.getY() - 1, rung.getZ(), What.HEART, name.equals("tower_top") ? What.STEP : What.FLOOR);
            d.set(rung.getX(), rung.getY(), rung.getZ(), What.ALTAR, ladder(p, Direction.SOUTH));
            for (int y = rung.getY() + 1; y <= roof.y(); y++) d.set(rung.getX(), y, rung.getZ(), What.AIR, ladder(p, Direction.SOUTH));
        }
        if (top == null) return null;
        BlockPos foot = CityTops.at(CityTops.corner(base), CityTops.settings(base), new BlockPos(3, -low, 3));
        int span = steps(CityTops.corner(top).getY() + 1 - foot.getY());
        if (span > UpfallClusterBlock.SPAN_MAX) return null;
        BlockPos altarFoot = null;
        int altarSpan = 0;
        if (holds != null) {
            CityTops.Roof roof = CityTops.roof(CityTops.name(holds));
            altarFoot = CityTops.at(CityTops.corner(holds), CityTops.settings(holds), roof.ladder());
            altarSpan = steps(roof.y() + 1 - roof.ladder().getY());
        }
        return new CityBeamPiece(cells, foot, span, altarFoot, altarSpan, ((CityPiece) base).endoverhaul$sound() && ((CityPiece) top).endoverhaul$sound(), state);
    }

    private static int steps(int blocks) {
        return (blocks + UpfallClusterBlock.SPAN_STEP - 1) / UpfallClusterBlock.SPAN_STEP;
    }

    private static What ladder(StructurePiece p, Direction facing) {
        return What.ladder(CityTops.settings(p).getRotation().rotate(facing));
    }

    /** The next piece of the tower {@code p} is part of, up; null: it was its top. */
    @Nullable
    private static StructurePiece next(List<StructurePiece> pieces, StructurePiece p) {
        for (StructurePiece q : pieces) {
            if (q == p || !(q instanceof CityPiece c) || c.endoverhaul$builtOn() != p) continue;
            String n = CityTops.name(q);
            if (n.startsWith("tower_") || n.startsWith("fat_tower_") || n.equals("hall")) return q;
        }
        return null;
    }

    private static boolean hasBridge(List<StructurePiece> pieces, StructurePiece p) {
        for (StructurePiece q : pieces) if (q instanceof CityPiece c && c.endoverhaul$builtOn() == p && (CityTops.name(q).equals("bridge_end") || CityTops.name(q).equals("lamp_room"))) return true;
        return false;
    }

    private interface Under {
        What at(int x, int z);
    }

    /** Sets cells in one piece's own coordinates. */
    private record Drawing(Map<BlockPos, Cell> cells, StructurePiece piece) {
        void set(int x, int y, int z, What live, What dead) {
            cells.put(CityTops.at(CityTops.corner(piece), CityTops.settings(piece), new BlockPos(x, y, z)), new Cell(live, dead));
        }

        /** The floor round the beam's opening, and nothing over that: what grew on a floor that was whole would lie on it like a lid. */
        void ring(int x, int y, int z, What live, Under dead) {
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (dx != 0 || dz != 0) set(x + dx, y, z + dz, live, dead.at(x + dx, z + dz));
            set(x, y + 1, z, What.AIR, What.AIR);
        }
    }

    // ---------------------------------------------------------------- building

    @Override
    public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator gen, RandomSource random, BoundingBox chunk, ChunkPos pos, BlockPos pivot) {
        for (var e : cells.entrySet()) {
            if (!chunk.isInside(e.getKey())) continue;
            BlockState s = CityStone.of(state, block(e.getValue().live));
            if (state == CityState.DECAYING && worn(level.getSeed(), e.getKey()) && ModCities.crumbledShape(s) instanceof BlockState w) s = w;
            level.setBlock(e.getKey(), s, 2);
        }
    }

    private static boolean worn(long seed, BlockPos q) {
        return CityState.roll(seed, q.getX(), q.getY(), q.getZ(), WEAR) < EndOverhaulConfig.cityCrumble();
    }

    private BlockState block(What w) {
        return switch (w) {
            case AIR -> Blocks.AIR.defaultBlockState();
            case FLOOR -> Blocks.PURPUR_BLOCK.defaultBlockState();
            case LEDGE -> Blocks.PURPUR_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
            case STEP -> Blocks.PURPUR_SLAB.defaultBlockState();
            case HEART -> ModGravity.UPFALL_CRYSTAL.get().defaultBlockState();
            case BEAM -> cluster(span);
            case ALTAR -> cluster(altarSpan);
            default -> ModChorusWood.CHORUS_LADDER.get().defaultBlockState().setValue(LadderBlock.FACING, Direction.from2DDataValue(w.ordinal() - What.LADDER_S.ordinal()));
        };
    }

    private static BlockState cluster(int span) {
        return ModGravity.UPFALL_CLUSTER.get().defaultBlockState().setValue(UpfallClusterBlock.FACING, Direction.UP).setValue(UpfallClusterBlock.NATURAL, true)
                .setValue(UpfallClusterBlock.SPAN, span).setValue(UpfallClusterBlock.SHAFT, true);
    }

    /**
     * A living city's domain has died: what a beam dead in a ruin leaves, in {@code in}; nothing when this one runs on. Before the tower itself
     * decays, which then finds what it was built with. Only the city's own blocks, never what a player put there. Returns the blocks changed.
     */
    int fall(ServerLevel end, BoundingBox in) {
        if (lives(end.getSeed())) return 0;
        int changed = 0;
        for (var e : cells.entrySet()) {
            BlockPos q = e.getKey();
            Cell c = e.getValue();
            if (!in.isInside(q) || c.live == c.dead || c.dead.ordinal() >= What.LADDER_S.ordinal()) continue;
            BlockState was = end.getBlockState(q);
            if (!same(was, CityStone.of(CityState.DOMAIN, block(c.live)))) continue;
            end.setBlock(q, block(c.dead), Block.UPDATE_CLIENTS);
            changed++;
        }
        for (var e : cells.entrySet()) { // then the ladders, each where its wall still stands
            BlockPos q = e.getKey();
            Cell c = e.getValue();
            if (!in.isInside(q) || c.dead.ordinal() < What.LADDER_S.ordinal()) continue;
            BlockState was = end.getBlockState(q), ladder = block(c.dead);
            // a crystal goes with the floor under it
            if (!same(was, CityStone.of(CityState.DOMAIN, block(c.live))) && !(c.live == What.ALTAR && was.isAir()) || !ladder.canSurvive(end, q)) continue;
            end.setBlock(q, ladder, Block.UPDATE_CLIENTS);
            changed++;
        }
        return changed;
    }

    /** Whether {@code s} is still what was set there: a crystal may have grown shards. */
    private static boolean same(BlockState s, BlockState set) {
        return s.is(set.getBlock()) && (s == set || s.hasProperty(UpfallClusterBlock.RIPE));
    }
}
