package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.city.CityPiece;
import io.github.rowena151.endoverhaul.city.CityState;
import io.github.rowena151.endoverhaul.city.EndCities;
import io.github.rowena151.endoverhaul.config.UndercroftConfig;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.dungeon.TrialHalls;
import io.github.rowena151.endoverhaul.dungeon.TrialHalls.Kind;
import io.github.rowena151.endoverhaul.moth.MothCocoonBlock;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * One room under an End City ({@link CityUndercroft}): built as a trial dungeon's room is, but of the city's own purpur,
 * amethyst and dark slate, and with rooms only a city has: the stair through its base floor, a Shulkers' roost, a moth
 * nursery, the pillared hall, the dry dock and the chorus garden. In a Domain City it is whole and lit; under a Decaying
 * City it is worn, dim and partly fallen in. Its cores run the {@code city_undercroft_*} themes.
 */
public class CityUndercroftPiece extends TrialHallsPiece implements CityPiece {
    /** The biome id its themes name in place of a real one: no other core ever takes them. */
    public static final String GROUND = "endoverhaul:end_city";
    private static final int FOOT = -TrialHalls.CITY_DEPTH;

    private CityState state;

    CityUndercroftPiece(BlockPos start, long seed, TrialHalls.Room room, List<BoundingBox> opens, CityState state) {
        super(ModCities.UNDERCROFT_PIECE.get(), start, seed, room, opens, null, HallsLook.city(state == CityState.DECAYING), state != CityState.DECAYING, false, null);
        this.state = state;
    }

    public CityUndercroftPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModCities.UNDERCROFT_PIECE.get(), tag, null, HallsLook.city(EndCities.read(tag) == CityState.DECAYING));
        this.state = EndCities.read(tag);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        EndCities.write(tag, state);
    }

    /** Whether a {@code kind} of piece of {@code structure} lies within {@code clear} blocks of {@code pos}. Reads the region's own structure starts, as vanilla's decoration does: thread safe. */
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

    // ---- the city's own stone ----

    @Override
    protected void set(int x, int y, int z, BlockState s) {
        super.set(x, y, z, io.github.rowena151.endoverhaul.city.CityStone.of(state, s));
    }

    private boolean worn() {
        return !alive;
    }

    private static BlockState b(net.minecraft.world.level.block.Block block) {
        return block.defaultBlockState();
    }

    @Override
    protected BlockState wall(int x, int y, int z) {
        double r = patch(x, y, z, 23);
        if (r < (worn() ? 0.22 : 0.08)) return b(ModEndStone.CRACKED_END_STONE_BRICKS.get());
        if (worn() && r > 0.8) return b(ModEndStone.MOSSY_END_STONE_BRICKS.get());
        return BRICKS;
    }

    @Override
    protected BlockState purpur(int x, int y, int z) {
        return worn() ? super.purpur(x, y, z) : PURPUR;
    }

    /** Pillars are amethyst in a Domain City, like all of its pillars, and purpur in a Decaying one. */
    @Override
    protected BlockState pillar(int x, int y, int z) {
        return worn() && patch(x, y, z, 14) < 0.25 ? b(ModCities.CRUMBLED_PURPUR_PILLAR.get()) : look.pillar();
    }

    @Override
    protected BlockState debris(int x, int y, int z) {
        double r = roll(x, y, z, 41);
        return r < 0.4 ? loose() : r < 0.7 ? b(ModCities.CRUMBLED_PURPUR.get()) : wall(x, y, z);
    }

    /** The main way is five high, so that a wave's leader (a Stilled, bigger than its kind) can follow anyone who backs into it. */
    @Override
    int doorHigh() {
        return room.kind().side() ? super.doorHigh() : 5;
    }

    /** Its way in, as high as it is really cut. */
    BoundingBox door() {
        return BoundingBox.fromCorners(at(-1, 1, -1), at(1, doorHigh(), -1));
    }

    /** Nothing has broken under a living city. */
    @Override
    void columnOrStump(int u, int v) {
        if (worn()) super.columnOrStump(u, v);
        else column(u, v, true);
    }

    @Override
    BlockState tread(int u, int y, int v) {
        if (room.chamber() == TrialHalls.Chamber.DRYDOCK) {
            int along = Math.abs(v - room.chamber().coreV());
            if (Math.abs(u) <= TrialHalls.hull(along)) // the deck, unplanked round the edge
                return Math.abs(u) == TrialHalls.hull(along) && along <= 9 ? purpur(u, y, v) : b(ModChorusWood.CHORUS_PLANKS.get());
            if (y < 0) return patch(u, y, v, 26) < 0.3 ? b(ModEndStone.END_COBBLESTONE.get()) : b(ModGround.VOID_SLATE_BRICKS.get());
        }
        if (room.chamber() == TrialHalls.Chamber.GARDEN && y == 1)
            return bedEdge(u, v) ? purpur(u, y, v) : patch(u, y, v, 26) < 0.3 ? b(ModGround.CHORUS_LOAM.get()) : END_STONE;
        BlockState laid = super.tread(u, y, v);
        return worn() && laid == look.floor() && patch(u, 0, v, 26) < 0.34 ? look.worn() : laid;
    }

    @Override
    void tell(TrialCoreBlockEntity core) {
        core.setGround(GROUND);
        core.setWild(); // a city is no satellite: the way to the dragon is not earned here
    }

    // ---- rooms ----

    @Override
    void more() {
        switch (room.kind()) {
            case STAIR -> stairwell();
            case ROOST -> roost();
            case NURSERY -> nursery();
            default -> {}
        }
    }

    /** Eight cells round a post, one step up on each side and a landing in each corner: four blocks a turn. Told from its middle, one in from the way in. */
    private void stairwell() {
        for (int y = FOOT - 1; y <= -1; y++)
            for (int x = -3; x <= 3; x++)
                for (int z = -3; z <= 3; z++) {
                    int far = Math.max(Math.abs(x), Math.abs(z));
                    if (far == 3 || y == FOOT - 1) {
                        if (y < -1) seal(x, y, z + 1);
                    } else if (far == 2 || y == FOOT) {
                        if (!inside(x, y, z + 1) || y == FOOT) set(x, y, z + 1, y == FOOT + 1 ? look.dado() : wall(x, y, z));
                    } else set(x, y, z + 1, AIR);
                }
        // The well's rim in the base floor, sound whatever has seeped or crumbled there, and open air over it.
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++) {
                boolean rim = Math.max(Math.abs(x), Math.abs(z)) == 2;
                set(x, 0, z + 1, rim ? look.accent() : AIR);
                if (!rim) for (int y = 1; y <= 3; y++) {
                    if (altarAt(x, y, z)) continue;
                    if (inClip(x, y, z + 1)) level().getChunk(at(x, y, z + 1)).removeBlockEntity(at(x, y, z + 1));
                    set(x, y, z + 1, AIR);
                }
            }
        int[][] ring = {{1, 1}, {1, 0}, {1, -1}, {0, -1}, {-1, -1}, {-1, 0}, {-1, 1}, {0, 1}};
        Direction[] up = {null, Direction.NORTH, null, Direction.WEST, null, Direction.SOUTH, null, Direction.EAST};
        int y = FOOT;
        for (int i = 1; y < 0 || up[i % 8] == null; i++) {
            int[] c = ring[i % 8];
            Direction d = up[i % 8];
            if (d != null) set(c[0], ++y, c[1] + 1, stair(look.stairs(), d, false));
            else set(c[0], y, c[1] + 1, y == 0 ? look.accent() : purpur(c[0], y, c[1]));
        }
        // The post in the middle carries the light down, and shows from the base floor that there is a way.
        for (y = FOOT + 1; y <= 0; y++) set(0, y, 1, Math.floorMod(y, 4) == 3 && lit(0, y, 1) ? lamp() : pillar(0, y, 1));
        if (!altarAt(0, 1, 0)) set(0, 1, 1, b(Blocks.END_ROD));
    }

    /** The city's Void Altar, if it stands in the base floor's middle: it stays, on top of the post. */
    private boolean altarAt(int x, int y, int z) {
        return x == 0 && y == 1 && z == 0 && inClip(x, y, z + 1) && level().getBlockState(at(x, y, z + 1)).is(ModEnchanting.VOID_ALTAR.get());
    }

    /** Niches a shell wide in both walls, some with a light left in them, and in a living city one of the high ones is slept in. */
    private void roost() {
        for (int s = -1; s <= 1; s += 2)
            for (int v = 1; v <= 5; v += 2)
                for (int y = 1; y <= 3; y += 2) {
                    set(5 * s, y, v, look.dado());
                    set(4 * s, y, v, AIR);
                    set(4 * s, y + 1, v, purpur(4 * s, y + 1, v));
                    if (y == 1 && roll(s, y, v, 110) < 0.4) candles(4 * s, y, v, 111);
                }
        for (int s = -1; s <= 1; s += 2) pilaster(3 * s, 7, 1, room.high(), s < 0 ? Direction.EAST : Direction.WEST);
        corbels(-3, 0, 3, 7, room.high());
        hangLamp(0, 3, 1);
        set(0, 4, 8, lamp()); // a prize is never in the dark
        for (int s = -1; s <= 1; s += 2) if (roll(s, 1, 7, 112) < 0.5) urn(s, 1, 7);
        lesserVault(Direction.NORTH);
        if (worn()) cobwebs(-3, 0, 3, 7, room.high() - 1, 0.1);
        else for (int i = 0, k = Math.floorMod(room.salt(), 4); i < UndercroftConfig.roostShulkers(); i++, k = (k + 1) % 4) shulker(k % 2 == 0 ? -4 : 4, 3, k < 2 ? 5 : 3);
    }

    private void shulker(int u, int y, int v) {
        if (!inClip(u, y, v)) return;
        Shulker s = EntityType.SHULKER.create(level().getLevel());
        if (s == null) return;
        BlockPos p = at(u, y, v);
        s.setPos(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
        s.setPersistenceRequired();
        level().addFreshEntityWithPassengers(s);
    }

    /** Where a ship's wings begin: chorus in planters for a moth to feed on, and in a living city its cocoon on the far wall. */
    private void nursery() {
        for (int s = -1; s <= 1; s += 2) {
            for (int v = 1; v <= 5; v++) set(3 * s, 1, v, v == 1 || v == 5 ? purpur(3 * s, 1, v) : END_STONE);
            for (int v = 2; v <= 4; v += 2) stalk(3 * s, 2, v, 1 + (int) (roll(s, 0, v, 113) * 2), null);
            sconceLamp(4 * s, 3, 3, true);
        }
        // a round purple window, lit from behind, with the cocoon in its middle
        for (int u = -2; u <= 2; u++)
            for (int y = 1; y <= 5; y++) {
                int d = Math.abs(u) + Math.abs(y - 3);
                if (d <= 3) set(u, y, 7, d == 0 || d > 1 ? purpur(u, y, 7) : b(Blocks.PURPLE_STAINED_GLASS));
                if (d == 1) set(u, y, 8, lamp());
            }
        if (alive) set(0, 3, 6, b(ModUnder.MOTH_COCOON.get()).setValue(MothCocoonBlock.FACING, Direction.NORTH).setValue(MothCocoonBlock.LIT, true));
        else cobwebs(-3, 0, 3, 6, room.high(), 0.12);
        if (roll(0, 1, 6, 114) < 0.6) urn(roll(0, 2, 6, 114) < 0.5 ? -2 : 2, 1, 6);
        grow(0.1);
    }

    /** A stem of chorus {@code high} tall (two at least, with an arm) on (u, y - 1, v), an arm out of its top cell if {@code arm} is given, its flowers long opened. */
    private void stalk(int u, int y, int v, int high, Direction arm) {
        BlockState flower = b(Blocks.CHORUS_FLOWER).setValue(ChorusFlowerBlock.AGE, ChorusFlowerBlock.DEAD_AGE), stem = b(Blocks.CHORUS_PLANT).setValue(PipeBlock.UP, true).setValue(PipeBlock.DOWN, true);
        for (int i = 0; i < high; i++) {
            BlockState s = stem;
            // the plant's links don't turn with the room: named as the world has them
            if (arm != null && i == high - 1) s = s.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(turn.rotate(arm)), true);
            set(u, y + i, v, s);
        }
        // a stem that branches keeps the cell over it empty, or the game takes the plant for one that can't stand
        if (arm == null) {
            set(u, y + high, v, flower);
            return;
        }
        int x = u + arm.getStepX(), z = v + arm.getStepZ();
        set(x, y + high - 1, z, b(Blocks.CHORUS_PLANT).setValue(PipeBlock.UP, true).setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(turn.rotate(arm.getOpposite())), true));
        set(x, y + high, z, flower);
    }

    // ---- chambers ----

    @Override
    void moreFurnish(int m) {
        switch (room.chamber()) {
            case HALL -> hall(m);
            case DRYDOCK -> drydock(m);
            case GARDEN -> garden(m);
            default -> {}
        }
    }

    /** What every chamber under a city has, the ones out in the End's kinds too. */
    @Override
    void dress() {
        if (room.chamber() != null) {
            vaultWindow();
            if (worn()) cobwebs(-room.half(), 0, room.half(), room.len() - 1, room.high(), 0.05);
        }
        if (!worn()) return;
        if (room.chamber() != null) fallIn();
        seep();
    }

    /**
     * Where a dead city's weight came through its yard: a corner of the chamber's roof on the floor, and whatever stood there
     * under it. The hollow over it goes no higher than two blocks, so that it stays under the city's own ground.
     */
    private void fallIn() {
        TrialHalls.Chamber c = room.chamber();
        if (c == TrialHalls.Chamber.GARDEN) return; // its chorus holds that roof
        List<int[]> spots = new ArrayList<>(), fallen = new ArrayList<>();
        for (int u = -room.half(); u <= room.half(); u++) for (int v = 0; v < room.len(); v++) {
            if (!canFall(c, u, v)) continue;
            int cells = 0, f = floor(u, v), top = TrialHalls.ceiling(room, u, v);
            for (int du = -2; du <= 2; du++) for (int dv = -2; dv <= 2; dv++) if (under(du, dv) && canFall(c, u + du, v + dv) && floor(u + du, v + dv) == f && TrialHalls.ceiling(room, u + du, v + dv) == top) cells++;
            if (cells >= 8) spots.add(new int[] {u, v});
        }
        spots.sort(java.util.Comparator.comparingDouble(p -> roll(p[0], 0, p[1], 118)));
        for (int[] p : spots) {
            if (fallen.size() >= UndercroftConfig.roofFalls()) return;
            if (fallen.stream().anyMatch(o -> Math.hypot(o[0] - p[0], o[1] - p[1]) < 7)) continue;
            bringDown(c, p[0], p[1]);
            fallen.add(p);
        }
    }

    private static boolean under(int du, int dv) {
        return du * du + dv * dv <= 5;
    }

    /** Off every way and stair, clear of the fight, the vault and the ship, under a roof with ground enough over it. */
    private boolean canFall(TrialHalls.Chamber c, int u, int v) {
        int f = floor(u, v);
        return f != TrialHalls.ROCK && !way(u, v) && TrialHalls.climbs(room, u, v) < 0 && TrialHalls.ceiling(room, u, v) <= TrialHalls.CITY_DEPTH - 4
                && Math.hypot(u, v - c.coreV()) > c.reach + 0.5 && Math.hypot(u, v - c.vaultV()) >= 4 && (c != TrialHalls.Chamber.DRYDOCK || Math.abs(u) >= 7);
    }

    private void bringDown(TrialHalls.Chamber c, int u, int v) {
        int f = floor(u, v), top = TrialHalls.ceiling(room, u, v);
        int[][] cut = new int[7][7]; // how far up the roof is gone, with a rim of cells round the fall
        for (int du = -2; du <= 2; du++) for (int dv = -2; dv <= 2; dv++) {
            int x = u + du, z = v + dv;
            if (under(du, dv) && canFall(c, x, z) && floor(x, z) == f && TrialHalls.ceiling(room, x, z) == top) cut[du + 3][dv + 3] = Math.hypot(du, dv) < 0.7 + roll(x, 1, z, 118) ? 2 : 1;
        }
        for (int i = 0; i < 7; i++) for (int k = 0; k < 7; k++) {
            int x = u + i - 3, z = v + k - 3, up = cut[i][k];
            for (int h = 0; h <= 2; h++) {
                int y = top + h;
                if (h < up) set(x, y, z, AIR);
                else if (h > 0 && (up == h || near(cut, i, k, h))) set(x, y, z, roll(x, y, z, 118) < 0.5 ? loose() : rock(x, y, z)); // the hollow is closed all round
            }
            if (up == 0) continue;
            int heap = (int) Math.round(2 - Math.hypot(i - 3, k - 3) + roll(x, 2, z, 118) * 0.9);
            for (int y = f + 1; y < top; y++) set(x, y, z, y <= f + heap ? debris(x, y, z) : y == f + heap + 1 && roll(x, 3, z, 118) < 0.4 ? rubbleSlab() : AIR);
        }
    }

    /** Whether a cell beside (i, k) is gone {@code h} blocks up. */
    private static boolean near(int[][] cut, int i, int k, int h) {
        return i > 0 && cut[i - 1][k] > h || i < 6 && cut[i + 1][k] > h || k > 0 && cut[i][k - 1] > h || k < 6 && cut[i][k + 1] > h;
    }

    /** Void tears that have come up through a dead city's floors, as they do in its streets above: in pools along the walls, never on the way through, before a vault, nor where the trial is fought. */
    private void seep() {
        if (room.kind() == Kind.STAIR || room.kind() == Kind.POOL || room.kind() == Kind.STEPS) return;
        TrialHalls.Chamber c = room.chamber();
        int[] vault = lesser(); // its own floor stays dry, and the guard's beside it
        for (int u = -room.half(); u <= room.half(); u++)
            for (int v = 1; v < room.len(); v++) {
                int f = floor(u, v);
                if (f == TrialHalls.ROCK || way(u, v) || patch(u, 0, v, 119) >= UndercroftConfig.seep() || !flat(u, v, f)) continue;
                if (c != null && (Math.hypot(u, v - c.coreV()) < c.reach + 1 || Math.hypot(u, v - c.vaultV()) < 4 || c == TrialHalls.Chamber.GARDEN && f > 0)) continue;
                if (vault != null && Math.abs(u - vault[0]) <= 1 && Math.abs(v - vault[2]) <= 1) continue;
                // only under open air: what stands on the floor keeps its footing
                if (!inClip(u, f + 1, v) || !level().getBlockState(at(u, f + 1, v)).isAir() || level().getBlockState(at(u, f, v)).is(look.lamp().getBlock())) continue;
                // over pale stone, with the froglight that grows in such water: over dark slate it looks like a hole in the floor
                set(u, f - 1, v, roll(u, 0, v, 120) < 0.3 ? b(ModTearPond.TEAL_FROGLIGHT.get()) : END_STONE);
                set(u, f, v, b(ModFluids.VOID_TEARS_BLOCK.get()));
            }
    }

    /** Whether the floor round (u, v) lies level with it, so that nothing runs off. */
    private boolean flat(int u, int v, int f) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int x = u + d.getStepX(), z = v + d.getStepZ(), g = floor(x, z);
            if (g != TrialHalls.ROCK && g < f || g != TrialHalls.ROCK && TrialHalls.climbs(room, x, z) >= 0) return false;
        }
        return TrialHalls.climbs(room, u, v) < 0;
    }

    private void hall(int m) {
        int half = room.half(), top = room.high();
        // coffers of purpur between beams of brick
        for (int u = -half; u <= half; u++) for (int v = 0; v < room.len(); v++) if (Math.floorMod(u, 4) != 0 && Math.floorMod(v - m, 4) != 0) set(u, top + 1, v, purpur(u, top + 1, v));
        corbels(-half, 0, half, room.len() - 1, top);
        for (int s = -1; s <= 1; s += 2) {
            Direction in = s < 0 ? Direction.EAST : Direction.WEST;
            for (int v : new int[] {m - 6, m - 2, m + 2, m + 6}) if (!way((half - 1) * s, v)) pilaster(half * s, v, 1, top, in);
            for (int bay = -4; bay <= 4; bay += 4) if (bay != 0 || !busy((half + 1) * s, m)) window((half + 1) * s, 3, m + bay, s);
            for (int w : new int[] {-4, 4}) columnOrStump(4 * s, m + w);
            hangLamp(4 * s, m, 2);
            hangLamp(0, m + 4 * s, 2);
        }
    }

    /** A round window over a chamber's vault, in a ring of purpur, with a light behind it. */
    private void vaultWindow() {
        int far = room.len(), mid = TrialHalls.vaultFloor(room.chamber()) + 4;
        for (int u = -2; u <= 2; u++)
            for (int dy = -2; dy <= 2; dy++) {
                int du = Math.abs(u), y = mid + dy;
                if (du + Math.abs(dy) > 3) continue;
                boolean pane = du <= 1 && Math.abs(dy) <= 1;
                set(u, y, far, pane ? pane(u, y, far) : purpur(u, y, far));
                if (pane) set(u, y, far + 1, du + Math.abs(dy) == 0 ? lamp() : look.dado());
            }
    }

    private BlockState pane(int u, int y, int v) {
        return worn() && roll(u, y, v, 51) > 0.6 ? AIR : b(Blocks.PURPLE_STAINED_GLASS);
    }

    /** A tall purple pane in a side wall with a light behind it, {@code s} the side. */
    private void window(int u, int y, int v, int s) {
        for (int i = 0; i < 3; i++) {
            set(u, y + i, v, pane(u, y + i, v));
            set(u + s, y + i, v, i == 1 && lit(u, y, v) ? lamp() : look.dado());
        }
        set(u, y - 1, v, purpur(u, y - 1, v));
        set(u, y + 3, v, purpur(u, y + 3, v));
    }

    /** The hull on its props, frames standing over the half that was never planked in, a stump of a mast, and timber along the quays. */
    private void drydock(int m) {
        for (int w = -9; w <= 9; w++) {
            int h = TrialHalls.hull(Math.abs(w)), v = m + w;
            for (int u = -h; u <= h; u++) {
                boolean side = Math.abs(u) == h, end = Math.abs(w) == 9;
                set(u, -1, v, purpur(u, -1, v));
                // the hull draws in towards its keel
                set(u, -2, v, side ? stair(look.stairs(), end && Math.abs(u) < 1 ? w > 0 ? Direction.NORTH : Direction.SOUTH : u > 0 ? Direction.WEST : Direction.EAST, true) : BRICKS);
            }
            // her bulwarks, risen over the bow, a few planks along the half still in frame
            for (int s = -1; s <= 1; s += 2) {
                if (Math.abs(w) <= 1 || w == -9 || w > 0 && (w > 8 || roll(s, 1, v, 115) > 0.35)) continue;
                boolean bow = w <= -7;
                set(h * s, 1, v, bow || w > 0 ? purpur(h * s, 1, v) : stair(look.stairs(), s < 0 ? Direction.WEST : Direction.EAST, false));
                if (bow) set(h * s, 2, v, w == -8 ? purpur(h * s, 2, v) : slab(look.slab(), false));
            }
        }
        // planks out to either end, on a post
        for (int s = -1; s <= 1; s += 2) {
            for (int u = -1; u <= 1; u++) for (int y = -2; y <= -1; y++) set(u, y, m + 10 * s, u == 0 ? pillar(u, y, m + 10 * s) : AIR);
            for (int u = -1; u <= 1; u++) set(u, 0, m + 10 * s, slab(ModChorusWood.CHORUS_SLAB.get(), true));
            // props under the hull's sides
            for (int w : new int[] {-5, 0, 5}) for (int y = -2; y <= -1; y++) set(4 * s, y, m + w, b(look.fence()));
        }
        // the frames, a pair of ribs and the beam they carry
        for (int w : new int[] {3, 6}) {
            for (int s = -1; s <= 1; s += 2) {
                for (int y = 1; y <= 4; y++) set(3 * s, y, m + w, PILLAR);
                set(2 * s, 5, m + w, stair(look.stairs(), s < 0 ? Direction.WEST : Direction.EAST, true));
                set(3 * s, 5, m + w, purpur(3 * s, 5, m + w));
            }
            if (!worn() || w == 3) for (int u = -1; u <= 1; u++) set(u, 5, m + w, PURPUR_BEAM);
        }
        set(0, 4, m + 3, lamp());
        // a mast stepped and never raised further
        for (int y = 1; y <= 6; y++) set(0, y, m + 8, y == 6 ? lamp() : PILLAR);
        // timbers slung from the ceiling over the basin
        for (int s = -1; s <= 1; s += 2) {
            int c = room.high() + 1, w = s * (room.salt() % 2 == 0 ? 4 : -4);
            for (int k = -2; k <= 2; k++) set(5 * s, 4, m + w + k, PURPUR_BEAM_LONG);
            for (int k = -1; k <= 1; k += 2) for (int y = 5; y < c; y++) set(5 * s, y, m + w + k, chain());
            // more of it stacked on the quay, and lights along the wall and the basin's foot
            for (int v : new int[] {0, 25}) for (int k = 0; k < 2; k++) if (roll(s, k, v, 116) < 0.75) {
                set((9 + k) * s, 1, v, PURPUR_BEAM_LONG);
                set((9 + k) * s, 1, v + 1, PURPUR_BEAM_LONG);
                if (k == 1) set(10 * s, 2, v, PURPUR_BEAM_LONG);
            }
            for (int v : new int[] {4, 9, 17, 22}) sconceLamp((room.half() + 1) * s, 3, v, true);
            for (int v : new int[] {6, 13, 20}) if (lit(8 * s, -2, v)) set(8 * s, -2, v, lamp());
            for (int v : new int[] {8, 18}) hangLamp(9 * s, v, 3);
        }
    }

    private static final BlockState PURPUR_BEAM = PILLAR.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X), PURPUR_BEAM_LONG = PILLAR.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);

    /** The rim of one of the GARDEN's four beds. */
    private static boolean bedEdge(int u, int v) {
        int au = Math.abs(u), aw = Math.abs(v - TrialHalls.Chamber.GARDEN.coreV());
        return au == 3 || au == 7 || aw == 3 || aw == 8;
    }

    private void garden(int m) {
        int c = room.high() + 1;
        for (int su = -1; su <= 1; su += 2)
            for (int sw = -1; sw <= 1; sw += 2) {
                for (int au = 4; au <= 6; au++)
                    for (int aw = 4; aw <= 7; aw++) {
                        int u = au * su, v = m + aw * sw;
                        // glass overhead, daylight of a kind behind it
                        set(u, c, v, pane(u, c, v));
                        set(u, c + 1, v, lit(u, c, v) ? lamp() : look.dado());
                        if ((au + aw) % 2 == 0 && roll(u, 1, v, 117) < (worn() ? 0.75 : 0.6)) {
                            Direction arm = au == 5 ? null : Direction.from2DDataValue((int) (roll(u, 2, v, 117) * 4));
                            int high = 1 + (int) (roll(u, 3, v, 117) * 3);
                            stalk(u, 2, v, high, high > 1 && arm != null && clearFor(u, v, arm) ? arm : null);
                        } else if (roll(u, 4, v, 117) < 0.35 && empty(u, 2, v)) set(u, 2, v, b(ModGround.BREATH_MOSS_CARPET.get()));
                    }
                // a light on each bed's corner towards the core
                set(3 * su, 2, m + 3 * sw, b(Blocks.END_ROD).setValue(EndRodBlock.FACING, Direction.UP));
            }
        for (int s = -1; s <= 1; s += 2) {
            hangLamp(0, m + 7 * s, 3);
            for (int w : new int[] {-6, 6}) window((room.half() + 1) * s, 3, m + w, s);
        }
    }

    /** Whether an arm may reach out this way: over its own bed's rim or an odd cell, where no stem stands. */
    private boolean clearFor(int u, int v, Direction arm) {
        int x = u + arm.getStepX(), z = v + arm.getStepZ();
        return !way(x, z) && bedEdge(x, z);
    }
}
