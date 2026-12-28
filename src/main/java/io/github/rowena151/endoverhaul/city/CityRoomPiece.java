package io.github.rowena151.endoverhaul.city;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * A room of an End City that is ours, not the game's (Rowen, 2026-12-28): put in the place of one of the game's pieces as
 * the city is laid out ({@link CityLayout}), drawn from the seed and its place alone ({@link CityPlan}), and worn in a
 * Decaying City by the same rules as every other piece of it. World gen: thread safe, writes only inside the chunk being
 * placed, and asks the level nothing another chunk could answer otherwise.
 */
public class CityRoomPiece extends StructurePiece implements CityPiece {
    /** The rooms: what it is called, how wide, high and long it is, how far it reaches under its floor, and in how many ways it is built. */
    public enum Room {
        HALL("hall", CityHall.WIDE, CityHall.LANTERN, CityHall.LONG, CityHall.KEEL, CityHall.KINDS),
        WORKSHOP("workshop", CityHouse.WIDE, CityHouse.HIGH, CityHouse.WIDE, CityHouse.UNDER, CityHouse.KINDS),
        GALLERY("gallery", CityHouse.WIDE, CityHouse.HIGH, CityHouse.WIDE, CityHouse.UNDER, CityHouse.KINDS),
        LAMP("lamp_room", CityLampRoom.WIDE, CityLampRoom.HIGH, CityLampRoom.WIDE, CityLampRoom.UNDER, CityLampRoom.KINDS),
        YARD("yard", CityYard.WIDE, CityYard.HIGH, CityYard.LONG, CityYard.UNDER, CityYard.KINDS);

        final String id;
        final int wide, high, longs, under, kinds;

        Room(String id, int wide, int high, int longs, int under, int kinds) {
            this.id = id;
            this.wide = wide;
            this.high = high;
            this.longs = longs;
            this.under = under;
            this.kinds = kinds;
        }

        public int kinds() {
            return kinds;
        }

        static Room of(String id) {
            for (Room r : values()) if (r.id.equals(id)) return r;
            return HALL;
        }
    }

    private static final ResourceKey<LootTable> URN = ResourceKey.create(Registries.LOOT_TABLE, io.github.rowena151.endoverhaul.EndOverhaul.id("pots/city_room"));
    /** Rolls of the seed: what an urn holds, who is laden, which way somebody looks. */
    private static final int FULL = 128;

    private final Room room;
    private final int kind;
    /** How it joins what it was built to: of a hall, which corner of the tower its ladder comes up in ({@link CityHall#fromBelow}); under a house's tower, where the shaft comes down ({@link CityHouse#post}); of a yard, {@link CityYard#fit}. */
    private final int fit;
    private final BlockPos corner;
    private final Rotation turn;
    private CityState state;
    private boolean altar, sound;
    @Nullable
    private CityPiece builtOn;

    CityRoomPiece(Room room, int kind, int fit, BlockPos corner, Rotation turn, CityState state) {
        super(ModCities.ROOM_PIECE.get(), 0, box(room, fit, corner, turn));
        this.room = room;
        this.kind = kind;
        this.fit = fit;
        this.corner = corner;
        this.turn = turn;
        this.state = state;
    }

    public CityRoomPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModCities.ROOM_PIECE.get(), tag);
        room = Room.of(tag.getString("Template"));
        kind = Math.floorMod(tag.getInt("kind"), room.kinds);
        fit = tag.getInt("fit");
        corner = new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z"));
        turn = Rotation.values()[tag.getInt("turn") & 3];
        CityState s = EndCities.read(tag);
        state = s == null ? CityState.DOMAIN : s;
        altar = tag.getBoolean("altar");
        sound = tag.getBoolean("sound");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putString("Template", room.id); // what the game's own pieces call theirs
        tag.putInt("kind", kind);
        tag.putInt("fit", fit);
        tag.putInt("x", corner.getX());
        tag.putInt("y", corner.getY());
        tag.putInt("z", corner.getZ());
        tag.putInt("turn", turn.ordinal());
        EndCities.write(tag, state);
        tag.putBoolean("altar", altar);
        tag.putBoolean("sound", sound);
    }

    /** One by itself, for tests and tours. */
    public static CityRoomPiece alone(Room room, int kind, BlockPos corner, Rotation turn, CityState state) {
        return new CityRoomPiece(room, kind, room == Room.YARD ? CityYard.fit(2 - 2 * kind, 5) : kind, corner, turn, state);
    }

    private static BoundingBox box(Room room, int fit, BlockPos corner, Rotation turn) {
        return BoundingBox.fromCorners(at(corner, turn, new BlockPos(0, room == Room.YARD ? -CityYard.under(fit) : -room.under, 0)), at(corner, turn, new BlockPos(room.wide - 1, room.high, room.longs - 1)));
    }

    static BlockPos at(BlockPos corner, Rotation turn, BlockPos local) {
        return corner.offset(StructureTemplate.calculateRelativePosition(new StructurePlaceSettings().setRotation(turn), local));
    }

    /** Where a spot of the room's own coordinates lies in the world. */
    public BlockPos at(BlockPos local) {
        return at(corner, turn, local);
    }

    public Room room() {
        return room;
    }

    /** How a hall's tower stands turned under it ({@link CityHall#fromBelow}). */
    int quarter() {
        return fit;
    }

    /** Where the crystal of a tower on a house with this room stands, in the room's own coordinates. */
    BlockPos post() {
        return CityHouse.post(fit);
    }

    public int kind() {
        return kind;
    }

    public Rotation turn() {
        return turn;
    }

    public BlockPos corner() {
        return corner;
    }

    StructurePlaceSettings settings() {
        return new StructurePlaceSettings().setRotation(turn);
    }

    // ---- as a piece of its city ----

    @Override
    public CityState endoverhaul$cityState() {
        return state;
    }

    @Override
    public void endoverhaul$setCityState(CityState s) {
        state = s;
    }

    @Override
    public boolean endoverhaul$holdsAltar() {
        return altar;
    }

    @Override
    public void endoverhaul$setHoldsAltar() {
        altar = true;
    }

    @Override
    public boolean endoverhaul$sound() {
        return sound;
    }

    @Override
    public void endoverhaul$setSound() {
        sound = true;
    }

    @Override
    @Nullable
    public CityPiece endoverhaul$builtOn() {
        return builtOn;
    }

    @Override
    public void endoverhaul$setBuiltOn(CityPiece onto) {
        builtOn = onto;
    }

    // ---- building ----

    /** The room as drawn for a city that stands or lies in ruins. */
    public CityPlan plan(long seed, boolean worn) {
        CityPlan p = new CityPlan(seed, corner, worn);
        switch (room) {
            case HALL -> CityHall.draw(p, kind, fit);
            case WORKSHOP -> CityHouse.workshop(p, kind, fit);
            case GALLERY -> CityHouse.gallery(p, kind, fit);
            case LAMP -> CityLampRoom.draw(p, kind);
            case YARD -> CityYard.draw(p, kind, fit);
        }
        return p;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator gen, RandomSource random, BoundingBox chunk, ChunkPos pos, BlockPos pivot) {
        build(level, chunk, pivot);
    }

    /** Builds what of it lies in {@code chunk}. {@code city}: the foot of the city's first piece. Also for tests. */
    public void build(WorldGenLevel level, BoundingBox chunk, BlockPos city) {
        long seed = level.getSeed();
        boolean worn = state == CityState.DECAYING;
        if (worn && !sound && EndCities.dropsPiece(room.id, seed, corner)) return;
        CityPlan p = plan(seed, worn);
        StructurePlaceSettings settings = settings().setBoundingBox(chunk);
        for (var e : (worn ? aged(level, p, settings, city.getY()) : turned(p)).entrySet()) CityTops.set(level, e.getKey(), settings, state, e.getValue().rotate(turn));
        if (altar) CityTops.place(level, room.id, corner, settings, state);
        for (var e : p.cells().entrySet()) furnish(level, p, e.getKey(), e.getValue(), chunk);
        for (var one : p.folk) CityFolk.settle(level, one, at(one.at()), turn, city, state, chunk);
    }

    /** The drawing on its place in the world, its blocks not turned yet. */
    private Map<BlockPos, BlockState> turned(CityPlan p) {
        Map<BlockPos, BlockState> out = new LinkedHashMap<>();
        p.cells().forEach((q, s) -> out.put(at(q), s));
        return out;
    }

    /** The same after the ages the rest of the city has seen, with the way through it put back and nothing left hanging. */
    private Map<BlockPos, BlockState> aged(WorldGenLevel level, CityPlan p, StructurePlaceSettings settings, int baseY) {
        List<StructureTemplate.StructureBlockInfo> cells = new ArrayList<>();
        p.cells().forEach((q, s) -> cells.add(new StructureTemplate.StructureBlockInfo(q, s, null)));
        Map<BlockPos, BlockState> out = new LinkedHashMap<>();
        for (var b : StructureTemplate.processBlockInfos(level, corner, corner, EndCities.decaying(settings, room.id, level.getSeed(), baseY, NO_CUT, sound), cells, null)) out.put(b.pos(), b.state());
        for (BlockPos q : p.way) {
            BlockPos at = at(q);
            BlockState was = p.cells().get(q);
            if (was == null || was.isAir() || !out.containsKey(at) || !CityClimb.gone(out.get(at))) continue;
            BlockState c = ModCities.crumbledShape(was);
            out.put(at, c == null ? was : c);
        }
        // nothing fell where somebody stands (a Shulker sits in a niche of its own), nor on the climb to a gallery's vault or a yard's dock
        for (var one : p.folk) if (one.who() != CityPlan.Who.SENTRY) sweep(p, out, one.at().offset(-1, 0, -1), one.at().offset(1, 2, 1));
        for (BoundingBox b : climb()) sweep(p, out, new BlockPos(b.minX(), b.minY(), b.minZ()), new BlockPos(b.maxX(), b.maxY() + 2, b.maxZ()));
        Set<BlockPos> small = new LinkedHashSet<>();
        // held by what is beside it, so asked with its blocks turned as they will stand
        out.forEach((q, s) -> {
            if (CityPlan.small(s)) small.add(q);
        });
        for (BlockPos q : CityPlan.loose(small, q -> out.containsKey(q) ? out.get(q).rotate(turn) : Blocks.STONE.defaultBlockState())) out.put(q, Blocks.AIR.defaultBlockState());
        return out;
    }

    /** Takes out what age put where the drawing has air, but for what hangs there without being in the way. */
    private void sweep(CityPlan p, Map<BlockPos, BlockState> out, BlockPos from, BlockPos to) {
        for (BlockPos q : BlockPos.betweenClosed(from, to)) {
            BlockState was = p.cells().get(q), is = out.get(at(q));
            if ((was == null || was.isAir()) && is != null && !CitySettle.vine(is)) out.put(at(q), Blocks.AIR.defaultBlockState());
        }
    }

    /** What a block of the drawing becomes once it stands: a chest a vault, an urn one with something in it. */
    private void furnish(WorldGenLevel level, CityPlan p, BlockPos local, BlockState s, BoundingBox chunk) {
        BlockPos q = at(local);
        if (!chunk.isInside(q)) return;
        if (s.is(Blocks.CHEST)) {
            EndCities.vault(level, q, state, chunk, local.equals(p.topVault) && EndOverhaulConfig.cityTopVault());
            EndCities.roomAltar(level, q, chunk, state);
            if (room == Room.GALLERY) CityFolk.keepVault(level, corner, q);
        } else if (s.is(ModEndStone.FIRST_URN.get()) && level.getBlockState(q).is(s.getBlock())
                && CityState.roll(level.getSeed(), q.getX(), q.getY(), q.getZ(), FULL) < EndOverhaulConfig.cityRoomUrnChance())
            RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(level.getSeed() ^ q.asLong()), q, URN);
    }

    // ---- the city's fall, with the room standing ----

    /** What a room is built round, in the world: the Custodian's hall's top vault, the gallery's; null: nothing. For checks and tours. */
    @Nullable
    public BlockPos heart() {
        return room == Room.HALL ? at(CityHall.VAULT) : room == Room.GALLERY ? at(CityHouse.VAULTS[kind]) : null;
    }

    /** Where one comes into it, first, and what in it one must be able to walk to. For checks. */
    public List<BlockPos> walk() {
        return switch (room) {
            case HALL -> List.of(at(CityHall.COLUMN.atY(1)), heart());
            case WORKSHOP -> List.of(at(new BlockPos(4, 1, 4)), at(post()), at(new BlockPos(8, 1, 8)));
            case GALLERY -> List.of(at(new BlockPos(4, 1, 4)), at(post()), heart());
            case LAMP -> List.of(at(new BlockPos(3, 1, 6)), at(new BlockPos(9, 1, 6)), at(new BlockPos(6, 1, 3)));
            case YARD -> List.of(at(new BlockPos(7, 1, 1)), at(new BlockPos(8, 1, 13)), at(new BlockPos(12, 3, 8)), at(new BlockPos(7, 1 + CityYard.end(fit), 15 + 2 * Math.abs(CityYard.end(fit)))));
        };
    }

    /** Where one climbs to what the room holds, in its own coordinates. */
    private List<BoundingBox> climb() {
        return switch (room) {
            case GALLERY -> CityHouse.vaultWay(kind);
            case YARD -> List.of(CityYard.CLIMB);
            default -> List.of();
        };
    }

    private BoundingBox turned(BoundingBox b) {
        return BoundingBox.fromCorners(at(new BlockPos(b.minX(), b.minY(), b.minZ())), at(new BlockPos(b.maxX(), b.maxY(), b.maxZ())));
    }

    /** The boxes of it no hole may open in once its city decays: the way through it. */
    List<BoundingBox> wayBoxes() {
        return switch (room) {
            case HALL -> List.of(BoundingBox.fromCorners(at(new BlockPos(4, 0, 2)), at(new BlockPos(16, CityHall.ROOF, 12))), BoundingBox.fromCorners(at(new BlockPos(8, 0, 13)), at(new BlockPos(12, 1, 26))));
            // the floor from the stair to under the tower and the tower's own pillar, and the head of the stair
            case WORKSHOP, GALLERY -> {
                List<BoundingBox> way = new ArrayList<>(List.of(BoundingBox.fromCorners(at(new BlockPos(2, 0, 2)), at(new BlockPos(8, 0, 9))), BoundingBox.fromCorners(at(new BlockPos(5, -3, 3)), at(new BlockPos(9, 0, 6))),
                    BoundingBox.fromCorners(at(CityHouse.post(fit)), at(CityHouse.post(fit).offset(0, CityHouse.HIGH - 1, 2)))));
                for (BoundingBox b : climb()) way.add(turned(b));
                yield way;
            }
            case LAMP -> List.of(BoundingBox.fromCorners(at(new BlockPos(3, 0, 3)), at(new BlockPos(9, 0, 9))));
            case YARD -> List.of(BoundingBox.fromCorners(at(new BlockPos(5, 0, 0)), at(new BlockPos(10, 0, 14))), turned(CityYard.CLIMB));
        };
    }

    /** What its ruin has lost of the standing room goes, and what fell lies where it fell. Before the city's stone wears. */
    public int fall(ServerLevel end, BoundingBox in) {
        CityPlan whole = plan(end.getSeed(), false), ruin = plan(end.getSeed(), true);
        int n = 0;
        for (var e : whole.cells().entrySet()) {
            BlockPos q = at(e.getKey());
            BlockState to = ruin.cells().get(e.getKey());
            if (!in.isInside(q) || to == null || to == e.getValue() || ruin.way.contains(e.getKey()) && CityClimb.gone(to)) continue; // the way through it holds
            // only what still is as it was built: a player's own work stays
            if (end.getBlockState(q) != CityStone.of(CityState.DOMAIN, e.getValue()).rotate(turn)) continue;
            end.setBlock(q, to.rotate(turn), Block.UPDATE_CLIENTS);
            n++;
        }
        return n;
    }

    /** A few blocks that touch nothing else hang in the air; this many are a piece of the building. */
    private static final int ADRIFT = 8;

    /** After it: chains, lamps and urns whose hold has gone come down, and so does any crumb of stone that touches nothing. Over the chunk's edge too, whose neighbour may have gone first. */
    public int drop(ServerLevel end, BoundingBox in, Set<BlockPos> held) {
        BoundingBox near = in.inflatedBy(1);
        java.util.function.Function<BlockPos, BlockState> has = q -> end.isLoaded(q) ? end.getBlockState(q) : Blocks.STONE.defaultBlockState();
        Set<BlockPos> small = new LinkedHashSet<>(), stone = new LinkedHashSet<>();
        CityPlan whole = plan(end.getSeed(), false), ruin = plan(end.getSeed(), true);
        Set<net.minecraft.world.level.block.Block> own = new java.util.HashSet<>(); // what the room is made of: a player's own work stays
        for (CityPlan p : List.of(whole, ruin)) for (BlockState s : p.cells().values()) for (CityState c : CityState.values()) own.add(CityStone.of(c, s).getBlock());
        own.remove(Blocks.AIR);
        for (var e : whole.cells().entrySet()) {
            BlockPos q = at(e.getKey());
            BlockState then = ruin.cells().get(e.getKey());
            if (e.getValue().isAir() && (then == null || then.isAir())) continue; // the city never had anything there
            if (!near.isInside(q) || !end.isLoaded(q)) continue;
            BlockState s = end.getBlockState(q);
            if (!own.contains(s.getBlock()) && !CitySettle.built(s)) continue;
            if (CityPlan.small(s)) small.add(q);
            else if (!s.isAir()) stone.add(q);
        }
        Set<BlockPos> down = CityPlan.loose(small, has);
        down.removeAll(held);
        for (BlockPos q : stone) {
            if (down.contains(q)) continue;
            Set<BlockPos> crumb = adrift(end, q, down, has, own);
            if (java.util.Collections.disjoint(crumb, held)) down.addAll(crumb);
        }
        for (BlockPos q : down) end.setBlock(q, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        return down.size();
    }

    static Set<BlockPos> adrift(ServerLevel end, BlockPos from) {
        return adrift(end, from, Set.of(), q -> end.isLoaded(q) ? end.getBlockState(q) : Blocks.STONE.defaultBlockState(), Set.of());
    }

    /** All that hangs together with {@code from}, if that is only a crumb of the city (its stone and small things, and what is {@code own}) and nothing one uses; else empty. */
    private static Set<BlockPos> adrift(ServerLevel end, BlockPos from, Set<BlockPos> down, java.util.function.Function<BlockPos, BlockState> has, Set<net.minecraft.world.level.block.Block> own) {
        Set<BlockPos> all = new LinkedHashSet<>(Set.of(from));
        List<BlockPos> open = new ArrayList<>(all);
        while (!open.isEmpty()) {
            BlockPos q = open.remove(open.size() - 1);
            BlockState is = has.apply(q);
            if (end.isLoaded(q) && end.getBlockEntity(q) != null || !CitySettle.built(is) && !CitySettle.vine(is) && !CityPlan.small(is) && !own.contains(is.getBlock())) return Set.of();
            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
                BlockPos n = q.relative(d);
                if (down.contains(n) || has.apply(n).isAir() || !all.add(n)) continue;
                if (all.size() >= ADRIFT) return Set.of();
                open.add(n);
            }
        }
        return all;
    }
}
